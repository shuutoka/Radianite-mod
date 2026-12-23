package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

@Mixin({ShapelessRecipe.class,ShapedRecipe.class})
abstract class AlchemyMixin {
    @Inject(method="matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
            at=@At("RETURN"),cancellable=true)
    private void radiant$match(CraftingInput grid, Level level, CallbackInfoReturnable<Boolean> result){
        if(result.getReturnValueZ() && Alchemy.blocked(this,level))result.setReturnValue(false);
    }
}
