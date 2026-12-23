package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.animal.golem.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.damagesource.DamageSource;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
@Mixin(LivingEntity.class)
abstract class SurvivorMixin {
    @Unique private long radiant$luckyReady;
    @WrapOperation(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void radiant$hurt(LivingEntity entity,float hp,Operation<Void> original){
        float before=entity.getHealth();
        original.call(entity,hp);
        if(GAMEPLAY_NITWIT && entity instanceof Villager v && v.getHealth()<before && v.level() instanceof ServerLevel l
                && l.getGameTime()>=radiant$luckyReady && LuckySurvivor.summon(l,v))
            radiant$luckyReady=l.getGameTime()+GAMEPLAY_NITWITCOOLDOWN;
    }
    @Inject(method="die",at=@At("TAIL"))
    private void radiant$death(DamageSource source,CallbackInfo ci){
        if((Object)this instanceof SnowGolem guard && guard.level() instanceof ServerLevel l)LuckySurvivor.died(guard,l);
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void radiant$saveLucky(ValueOutput out,CallbackInfo ci){
        if(radiant$luckyReady>0)out.putLong("RadianiteLuckyReady",radiant$luckyReady);
    }
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void radiant$loadLucky(ValueInput in,CallbackInfo ci){
        if((Object)this instanceof Villager)radiant$luckyReady=in.getLongOr("RadianiteLuckyReady",0);
    }
}
