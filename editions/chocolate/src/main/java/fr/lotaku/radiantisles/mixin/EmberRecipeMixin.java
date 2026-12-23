package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

@Mixin(ShapedRecipe.class)
abstract class EmberRecipeMixin {
    @Unique private static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item> radiant$ember =
        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("radiant_isles","ember"));
    @Shadow @Final private ItemStackTemplate result;

    @Inject(method="matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
            at=@At("HEAD"), cancellable=true)
    private void radiant$recipe(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> callback) {
        if (result.item().is(radiant$ember) && !IslandChunkGenerator.active(level)) callback.setReturnValue(false);
    }
}
