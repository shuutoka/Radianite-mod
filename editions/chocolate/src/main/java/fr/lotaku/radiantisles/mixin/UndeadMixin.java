package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.tags.EntityTypeTags;

@Mixin(LivingEntity.class)
abstract class UndeadMixin {
    @Inject(method="canBeAffected",at=@At("RETURN"),cancellable=true)
    private void radiant$allow(MobEffectInstance effect,CallbackInfoReturnable<Boolean> result){
        var entity=(LivingEntity)(Object)this;
        if(!result.getReturnValueZ() && ReversedRegen.eligible(entity,effect)
                && entity.is(EntityTypeTags.IGNORES_POISON_AND_REGEN))result.setReturnValue(true);
    }
}
