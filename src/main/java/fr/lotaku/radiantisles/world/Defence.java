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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
/** Only close threats are considered; no goals or navigation targets are installed. */
final class Defence {
    private long ready,until,day=Long.MIN_VALUE,bookReady;
    private int used;
    private Guardian spirit;
    private record Shot(Item item,int range,int damage,int knockback,int delay){}
    private static final Shot FLINT=new Shot(Items.FLINT,GAMEPLAY_FLETCHERRANGE,GAMEPLAY_FLETCHERDAMAGE,GAMEPLAY_FLETCHERKNOCKBACK,GAMEPLAY_FLETCHERCOOLDOWN);
    private static final Shot CLAY=new Shot(Items.CLAY_BALL,GAMEPLAY_MASONRANGE,GAMEPLAY_MASONDAMAGE,GAMEPLAY_MASONKNOCKBACK,GAMEPLAY_MASONCOOLDOWN);
    private static final Shot AXE=new Shot(Items.STONE_AXE,GAMEPLAY_BUTCHERRANGE,GAMEPLAY_BUTCHERDAMAGE,GAMEPLAY_BUTCHERKNOCKBACK,GAMEPLAY_BUTCHERCOOLDOWN);
    private static final Shot BOOK=new Shot(Items.ENCHANTED_BOOK,GAMEPLAY_BOOKRANGE,GAMEPLAY_BOOKDAMAGE,GAMEPLAY_BOOKKNOCKBACK,GAMEPLAY_BOOKCOOLDOWN);
    void save(ValueOutput out){
        if(ready==0 && until==0)return;
        out.putLong("RadianiteGuardReady",ready);out.putLong("RadianiteSpiritEnd",until);
        out.putLong("RadianiteSpiritDay",day);out.putInt("RadianiteSummons",used);
        out.putLong("RadianiteBook",bookReady);
    }
    void load(ValueInput in){
        ready=in.getLongOr("RadianiteGuardReady",0);until=in.getLongOr("RadianiteSpiritEnd",0);
        day=in.getLongOr("RadianiteSpiritDay",Long.MIN_VALUE);used=in.getIntOr("RadianiteSummons",0);
        bookReady=in.getLongOr("RadianiteBook",0);
    }
    void tick(ServerLevel l,Villager v,long now){
        var job=v.getVillagerData().profession();
        if(GAMEPLAY_LIBRARIAN && job.is(VillagerProfession.LIBRARIAN)){
            boolean fresh=now>=until;
            if(fresh){
                if(now<ready)return;
                long today=VillageSkills.day(l);
                if(today>day){day=today;used=0;}
                if(day!=today || used>=GAMEPLAY_SPIRITDAILY || nearest(l,v,GAMEPLAY_SUMMONRANGE)==null)return;
            }
            if(spirit==null || spirit.isRemoved()){
                var entity=new Guardian(l,v,this);
                if(!l.addFreshEntity(entity))return;
                spirit=entity;
                if(fresh){until=now+GAMEPLAY_SPIRITDURATION;ready=now+GAMEPLAY_SUMMONCOOLDOWN;used++;}
            }
            return;
        }
        if(now<ready)return;
        Shot shot=GAMEPLAY_FLETCHER && job.is(VillagerProfession.FLETCHER)?FLINT:
            GAMEPLAY_MASON && job.is(VillagerProfession.MASON)?CLAY:
            GAMEPLAY_BUTCHER && job.is(VillagerProfession.BUTCHER)?AXE:null;
        if(shot!=null && shoot(l,v,shot))ready=now+shot.delay;
    }
    private static boolean hostile(Entity e){return (e instanceof Zombie || e instanceof Pillager) && e.isAlive();}
    private static LivingEntity nearest(ServerLevel l,LivingEntity from,int range){
        double limit=range*range;
        LivingEntity best=null;
        for(var e:l.getEntitiesOfClass(LivingEntity.class,from.getBoundingBox().inflate(range),Defence::hostile)){
            double d=from.distanceToSqr(e);
            if(d<=limit && from.hasLineOfSight(e)){limit=d;best=e;}
        }
        return best;
    }
    private static boolean shoot(ServerLevel l,LivingEntity from,Shot shot){
        var target=nearest(l,from,shot.range);
        if(target==null)return false;
        var projectile=new Missile(l,from,shot);
        var start=projectile.position();
        var end=target.getBoundingBox().getCenter();
        var delta=end.subtract(start);
        if(l.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,from)).getType()!=HitResult.Type.MISS)return false;
        if(!l.getEntities(from,new AABB(start,end).inflate(.3),e->e instanceof LivingEntity && e!=target
                && !(e instanceof Guardian) && e.getBoundingBox().inflate(.2).clip(start,end).isPresent()).isEmpty())return false;
        projectile.shoot(delta.x,delta.y,delta.z,1.35f,0f);
        return l.addFreshEntity(projectile);
    }
    private static final class Missile extends Snowball {
        private final Shot shot;
        Missile(ServerLevel l,LivingEntity from,Shot shot){
            super(l,from,new ItemStack(shot.item));this.shot=shot;setNoGravity(true);
        }
        @Override public boolean shouldBeSaved(){return false;}
        @Override public void tick(){
            if(tickCount>18 || !IslandChunkGenerator.active(level())){discard();return;}
            super.tick();
        }
        @Override protected void onHitEntity(EntityHitResult hit){
            if(!(hit.getEntity() instanceof LivingEntity e) || !hostile(e) || !(level() instanceof ServerLevel l))return;
            var damage=damageSources().thrown(this,getOwner());
            if(!e.hurtServer(l,damage,shot.damage))return;
            if(shot.knockback>0)e.knockback(shot.knockback,-getDeltaMovement().x,-getDeltaMovement().z,damage,shot.damage);
            if(shot==BOOK)e.igniteForSeconds(GAMEPLAY_BOOKFIRESECONDS);
        }
    }
    private static final class Guardian extends Allay {
        private final Villager owner;
        private final Defence state;
        Guardian(ServerLevel l,Villager owner,Defence state){
            super(EntityTypes.ALLAY,l);this.owner=owner;this.state=state;
            setPos(owner.getX(),owner.getEyeY()+.65,owner.getZ());
            setCustomName(Component.translatable("entity.radiant_isles.guardian"));
            setNoAi(true);setSilent(true);setInvisible(true);setGlowingTag(true);setNoGravity(true);
            setPermanentlyInvulnerable(true);noPhysics=true;
        }
        @Override public void tick(){
            var l=(ServerLevel)level();
            long now=l.getGameTime();
            if(now>=state.until || !owner.isAlive() || owner.level()!=l || !IslandChunkGenerator.active(l)
                    || !owner.getVillagerData().profession().is(VillagerProfession.LIBRARIAN)){
                discard();return;
            }
            setPos(owner.getX()+.55*Math.cos(now*.07),owner.getEyeY()+.7+.12*Math.sin(now*.12),owner.getZ()+.55*Math.sin(now*.07));
            int rank=owner.getVillagerData().level();
            if((now+owner.getId())%20==0){
                int r=GAMEPLAY_AURARANGE;
                for(var e:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(r),
                        a->(a instanceof Player || a instanceof Villager || a instanceof IronGolem) && a.isAlive() && !a.isSpectator())){
                    if(distanceToSqr(e)>r*r)continue;
                    if(rank==1 || rank==3)e.addEffect(new MobEffectInstance(MobEffects.SPEED,61,0));
                    if(rank>=2)e.addEffect(new MobEffectInstance(MobEffects.REGENERATION,rank>=4?70:61,rank>=4?1:0));
                }
                if(rank>=5 && now>=state.bookReady && shoot(l,this,BOOK))state.bookReady=now+BOOK.delay;
            }
        }
        @Override public boolean shouldBeSaved(){return false;}
        @Override public boolean canPickUpLoot(){return false;}
        @Override public boolean isPickable(){return false;}
        @Override public boolean isPushable(){return false;}
        @Override public boolean isAttackable(){return false;}
        @Override public boolean hurtServer(ServerLevel l,DamageSource source,float amount){return false;}
        @Override public InteractionResult interact(Player p,InteractionHand hand,Vec3 at){return InteractionResult.FAIL;}
        @Override public void kill(ServerLevel l){discard();}
    }
}
