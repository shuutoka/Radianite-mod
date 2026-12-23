package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.*;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(MobEffectInstance.class)
abstract class RegenTickMixin {
    @WrapOperation(method="tickServer",at=@At(value="INVOKE",target="Lnet/minecraft/world/effect/MobEffect;shouldApplyEffectTickThisTick(II)Z"))
    private boolean radiant$interval(MobEffect effect,int duration,int amplifier,Operation<Boolean> original,
            @Local(argsOnly=true) LivingEntity target){
        if(ReversedRegen.eligible(target,(MobEffectInstance)(Object)this))
            return MobEffects.POISON.value().shouldApplyEffectTickThisTick(duration,amplifier);
        return original.call(effect,duration,amplifier);
    }

    @WrapOperation(method="tickServer",at=@At(value="INVOKE",target="Lnet/minecraft/world/effect/MobEffect;applyEffectTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;I)Z"))
    private boolean radiant$damage(MobEffect effect,ServerLevel level,LivingEntity target,int amplifier,Operation<Boolean> original){
        if(!ReversedRegen.eligible(target,(MobEffectInstance)(Object)this))
            return original.call(effect,level,target,amplifier);
        if(target.getHealth()>1)target.hurtServer(level,target.damageSources().magic(),Math.min(1,target.getHealth()-1));
        return true;
    }
}
