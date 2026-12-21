package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.entity.player.*;

@Mixin(Inventory.class)
abstract class PotionInventoryMixin {
    @Shadow @Final public Player player;

    @Inject(method="add(ILnet/minecraft/world/item/ItemStack;)Z",at=@At("HEAD"))
    private void radiant$merge(int slot,ItemStack stack,CallbackInfoReturnable<Boolean> callback){
        PotionStacks.prepare(player.level(),stack);
    }

    @Inject(method="setItem",at=@At("HEAD"))
    private void radiant$set(int slot,ItemStack stack,CallbackInfo callback){
        PotionStacks.prepare(player.level(),stack);
    }

    @Inject(method="getItem",at=@At("RETURN"))
    private void radiant$read(int slot,CallbackInfoReturnable<ItemStack> callback){
        PotionStacks.prepare(player.level(),callback.getReturnValue());
    }
}
