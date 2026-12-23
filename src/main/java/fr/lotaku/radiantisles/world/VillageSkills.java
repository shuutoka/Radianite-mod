package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.animal.golem.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
/** Persistent per-villager state. All deadlines use server game time. */
public final class VillageSkills {
    private static final class Supply {
        int count,used;
        long day=Long.MIN_VALUE,ready;
        final int capacity;
        Supply(int size){count=capacity=size;}
        boolean use(long now,int cooldown){if(count<=0 || now<ready)return false;count--;ready=now+cooldown;return true;}
        void load(ValueInput in,String key,String prefix){
            count=Math.clamp(in.getIntOr(key,capacity),0,capacity);
            ready=in.getLongOr(prefix+"Ready",0);
            day=in.getLongOr(prefix+"SupplyDay",Long.MIN_VALUE);
            used=in.getIntOr(prefix+"Refills",0);
        }
        void save(ValueOutput out,String key,String prefix){
            if(ready==0 && day==Long.MIN_VALUE && count==capacity)return;
            out.putInt(key,count);out.putLong(prefix+"Ready",ready);
            out.putLong(prefix+"SupplyDay",day);out.putInt(prefix+"Refills",used);
        }
    }
    private final Supply potions=new Supply(GAMEPLAY_CLERICCAPACITY),iron=new Supply(GAMEPLAY_SMITHCAPACITY);
    private boolean promoted;
    private long nextFeed;
    private final Defence defence=new Defence();
    private Uniform uniform;
    static long day(ServerLevel l){
        return l.registryAccess().get(net.minecraft.world.timeline.Timelines.OVERWORLD_DAY)
            .map(t->t.value().getPeriodCount(l.clockManager())).orElse((int)Math.floorDiv(l.getGameTime(),24000L));
    }
    public void load(ValueInput in){
        potions.load(in,"RadianitePotions","Radianite");
        iron.load(in,"RadianiteIron","RadianiteSmith");
        promoted=in.getBooleanOr("RadianiteMaster",false);
        nextFeed=in.getLongOr("RadianiteNextFeed",0);
        defence.load(in);
    }
    public void save(ValueOutput out){
        potions.save(out,"RadianitePotions","Radianite");
        iron.save(out,"RadianiteIron","RadianiteSmith");
        if(promoted)out.putBoolean("RadianiteMaster",true);
        if(nextFeed!=0)out.putLong("RadianiteNextFeed",nextFeed);
        defence.save(out);
    }
    public void work(ServerLevel l,Villager v){
        if(!IslandChunkGenerator.active(l) || v.isBaby() || !v.isAlive())return;
        var job=v.getVillagerData().profession();
        boolean cleric=GAMEPLAY_CLERICHEALING && job.is(VillagerProfession.CLERIC);
        if(!cleric && !(GAMEPLAY_WEAPONSMITH && job.is(VillagerProfession.WEAPONSMITH)))return;
        var stock=cleric?potions:iron;
        if(stock.count>=stock.capacity)return;
        var site=v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if(site==null || !site.dimension().equals(l.dimension()) || !site.pos().closerToCenterThan(v.position(),1.73)
                || !l.hasChunkAt(site.pos()) || !l.getBlockState(site.pos()).is(cleric?Blocks.BREWING_STAND:Blocks.GRINDSTONE))return;
        long today=day(l);
        if(today>stock.day){stock.day=today;stock.used=0;}
        if(stock.day!=today || stock.used>=(cleric?GAMEPLAY_CLERICDAILYRESTOCKS:GAMEPLAY_SMITHDAILYREFILLS))return;
        stock.count=stock.capacity;stock.used++;
    }
    public void tick(ServerLevel l,Villager v){
        long now=l.getGameTime();
        if(!v.isAlive() || v.isBaby() || !IslandChunkGenerator.active(l))return;
        var job=v.getVillagerData().profession();
        boolean armor=GAMEPLAY_ARMORER && job.is(VillagerProfession.ARMORER);
        if(armor || uniform!=null)uniform=Uniform.update(l,v,uniform,armor);
        if(v.isSleeping() || v.isTrading())return;
        if((now+v.getId())%20!=0)return;
        defence.tick(l,v,now);
        if(v.getBrain().isActive(Activity.PANIC))return;
        if(GAMEPLAY_CLERICHEALING && job.is(VillagerProfession.CLERIC)){
            boolean master=GAMEPLAY_MASTERCLERIC && v.getVillagerData().level()>=5;
            if(master && !promoted){potions.count=potions.capacity;promoted=true;}
            heal(l,v,now,master);
        }else if(GAMEPLAY_WEAPONSMITH && job.is(VillagerProfession.WEAPONSMITH)){
            if(iron.count<=0 || now<iron.ready)return;
            var target=weakest(l,v,3,true);
            if(target==null)return;
            float hp=target.getHealth();
            target.heal(25);
            if(target.getHealth()>hp){
                iron.use(now,GAMEPLAY_SMITHCOOLDOWN);
                target.playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_REPAIR,1,1);
            }
        }else if(now>=nextFeed){
            boolean sheep=GAMEPLAY_SHEPHERD && job.is(VillagerProfession.SHEPHERD);
            if(!sheep && !(GAMEPLAY_LEATHERWORKER && job.is(VillagerProfession.LEATHERWORKER)))return;
            nextFeed=now+GAMEPLAY_FEEDINTERVAL;
            int range=GAMEPLAY_FEEDRANGE;
            for(var a:l.getEntitiesOfClass(AgeableMob.class,v.getBoundingBox().inflate(range),
                    e->(sheep?e instanceof Sheep:e instanceof Cow) && e.isBaby() && e.isAlive())){
                if(v.distanceToSqr(a)<=range*range && v.hasLineOfSight(a) && ((Feeding)a).radiant$feed(now))break;
            }
        }
    }
    private static LivingEntity weakest(ServerLevel l,Villager v,int range,boolean onlyIron){
        LivingEntity best=null;float ratio=1;
        for(var e:l.getEntitiesOfClass(LivingEntity.class,v.getBoundingBox().inflate(range),
                a->(a instanceof IronGolem || !onlyIron && a instanceof Villager) && a.isAlive() && a.getHealth()<a.getMaxHealth())){
            float health=e.getHealth()/e.getMaxHealth();
            if(health>=ratio || v.distanceToSqr(e)>range*range || (e!=v && !v.hasLineOfSight(e)))continue;
            best=e;ratio=health;
        }
        return best;
    }
    private void heal(ServerLevel l,Villager v,long now,boolean master){
        if(potions.count<=0 || now<potions.ready)return;
        var best=weakest(l,v,GAMEPLAY_CLERICRANGE,false);
        if(best==null)return;
        var item=PotionContents.createItemStack(Items.SPLASH_POTION,master?Potions.STRONG_REGENERATION:Potions.HEALING);
        var potion=new ThrownSplashPotion(l,v,item);
        double dx=best.getX()-v.getX(),dz=best.getZ()-v.getZ();
        double dy=best.getY()+.18-potion.getY()+.04*(dx*dx+dz*dz);
        potion.shoot(dx,dy,dz,.85f,0f);
        if(l.addFreshEntity(potion))potions.use(now,GAMEPLAY_CLERICCOOLDOWN);
    }
    public static void trade(Villager v,MerchantOffer offer){
        Player player=v.getTradingPlayer();
        if(player==null || !IslandChunkGenerator.active(v.level()) || player.level()!=v.level())return;
        var job=v.getVillagerData().profession();
        int rank=v.getVillagerData().level();
        boolean tool=GAMEPLAY_TOOLSMITH && job.is(VillagerProfession.TOOLSMITH);
        if(tool || GAMEPLAY_FISHERMAN && job.is(VillagerProfession.FISHERMAN)){
            int chance=tool?(rank>=5?GAMEPLAY_TOOLMASTERCHANCE:rank==4?GAMEPLAY_TOOLEXPERTCHANCE:GAMEPLAY_TOOLBASICCHANCE)
                :(rank>=5?GAMEPLAY_FISHMASTERCHANCE:rank==4?GAMEPLAY_FISHEXPERTCHANCE:GAMEPLAY_FISHBASICCHANCE);
            int seconds=tool?(rank>=5?GAMEPLAY_TOOLMASTERSECONDS:rank==4?GAMEPLAY_TOOLEXPERTSECONDS:GAMEPLAY_TOOLBASICSECONDS)
                :(rank>=5?GAMEPLAY_FISHMASTERSECONDS:rank==4?GAMEPLAY_FISHEXPERTSECONDS:GAMEPLAY_FISHBASICSECONDS);
            if(v.getRandom().nextInt(100)<chance)player.addEffect(new MobEffectInstance(tool?MobEffects.HASTE:MobEffects.LUCK,seconds*20,0));
        }else if(GAMEPLAY_CARTOGRAPHER && job.is(VillagerProfession.CARTOGRAPHER)){
            var stack=offer.getResult();
            if(stack.is(Items.MAP) || stack.getItem() instanceof MapItem)
                player.addEffect(new MobEffectInstance(MobEffects.SPEED,20*(rank>=5?GAMEPLAY_MASTERMAPSECONDS:GAMEPLAY_MAPSECONDS),rank>=5?1:0));
        }
    }
}
