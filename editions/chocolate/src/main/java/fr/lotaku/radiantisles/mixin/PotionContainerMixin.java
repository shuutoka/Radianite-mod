package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.*;
@Mixin(BaseContainerBlockEntity.class)
abstract class PotionContainerMixin {
    @Inject(method="setItem",at=@At("HEAD"))
    private void radiant$set(int slot,ItemStack stack,CallbackInfo callback){
        PotionStacks.prepare(((BlockEntity)(Object)this).getLevel(),stack);
    }

    @Inject(method="getItem",at=@At("RETURN"))
    private void radiant$read(int slot,CallbackInfoReturnable<ItemStack> callback){
        PotionStacks.prepare(((BlockEntity)(Object)this).getLevel(),callback.getReturnValue());
    }
}
