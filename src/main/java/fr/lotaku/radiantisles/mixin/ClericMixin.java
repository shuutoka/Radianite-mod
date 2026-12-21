package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;

@Mixin(Villager.class)
abstract class ClericMixin implements Healer {
    @Unique private int radiant$stock=GAMEPLAY_CLERICCAPACITY;
    @Unique private long radiant$ready;
    @Unique private long radiant$day=Long.MIN_VALUE;
    @Unique private int radiant$used;

    @Unique private boolean radiant$cleric(ServerLevel level){
        var v=(Villager)(Object)this;
        return GAMEPLAY_CLERICHEALING && v.getVillagerData().profession().is(VillagerProfession.CLERIC)
            && !v.isBaby() && v.isAlive() && IslandChunkGenerator.active(level);
    }

    @Inject(method="customServerAiStep",at=@At("TAIL"))
    private void radiant$heal(ServerLevel level,CallbackInfo callback){
        var v=(Villager)(Object)this;
        long now=level.getGameTime();
        if(radiant$stock<=0 || now<radiant$ready || (now+v.getId())%20!=0 || !radiant$cleric(level)
            || v.isSleeping() || v.isTrading() || v.getBrain().isActive(Activity.PANIC))return;
        int range=GAMEPLAY_CLERICRANGE;
        LivingEntity best=null;
        float ratio=1;
        for(var target:level.getEntitiesOfClass(LivingEntity.class,v.getBoundingBox().inflate(range),
                e->(e instanceof Villager || e instanceof IronGolem) && e.isAlive() && e.getHealth()<e.getMaxHealth())){
            float health=target.getHealth()/target.getMaxHealth();
            if(health>=ratio || v.distanceToSqr(target)>range*range || (target!=v && !v.hasLineOfSight(target)))continue;
            best=target;
            ratio=health;
        }
        if(best==null)return;
        var item=PotionContents.createItemStack(Items.SPLASH_POTION,Potions.HEALING);
        var potion=new ThrownSplashPotion(level,v,item);
        double dx=best.getX()-v.getX(), dz=best.getZ()-v.getZ();
        double distance=Math.hypot(dx,dz);
        // Aim low; offset gravity along the flight. Self throws go straight down.
        double dy=best.getY()+.18-potion.getY()+.04*distance*distance;
        potion.shoot(dx,dy,dz,.85f,0f);
        if(level.addFreshEntity(potion)){
            radiant$stock--;
            radiant$ready=now+GAMEPLAY_CLERICCOOLDOWN;
        }
    }

    @Override public void radiant$work(ServerLevel level){
        if(!radiant$cleric(level) || radiant$stock>=GAMEPLAY_CLERICCAPACITY)return;
        var v=(Villager)(Object)this;
        var job=v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if(job==null || !job.dimension().equals(level.dimension()) || !job.pos().closerToCenterThan(v.position(),1.73)
                || !level.hasChunkAt(job.pos()) || !level.getBlockState(job.pos()).is(Blocks.BREWING_STAND))return;
        long today=level.registryAccess().get(net.minecraft.world.timeline.Timelines.OVERWORLD_DAY)
            .map(t->t.value().getPeriodCount(level.clockManager())).orElse((int)Math.floorDiv(level.getGameTime(),24000L));
        if(today>radiant$day){radiant$day=today;radiant$used=0;}
        if(today!=radiant$day || radiant$used>=GAMEPLAY_CLERICDAILYRESTOCKS)return;
        radiant$stock=GAMEPLAY_CLERICCAPACITY;
        radiant$used++;
    }

    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void radiant$save(ValueOutput out,CallbackInfo callback){
        if(radiant$ready==0 && radiant$day==Long.MIN_VALUE)return;
        out.putInt("RadianitePotions",radiant$stock);
        out.putLong("RadianiteReady",radiant$ready);
        out.putLong("RadianiteSupplyDay",radiant$day);
        out.putInt("RadianiteRefills",radiant$used);
    }

    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void radiant$load(ValueInput in,CallbackInfo callback){
        radiant$stock=Math.clamp(in.getIntOr("RadianitePotions",GAMEPLAY_CLERICCAPACITY),0,GAMEPLAY_CLERICCAPACITY);
        radiant$ready=in.getLongOr("RadianiteReady",0);
        radiant$day=in.getLongOr("RadianiteSupplyDay",Long.MIN_VALUE);
        radiant$used=Math.max(0,in.getIntOr("RadianiteRefills",0));
    }
}
