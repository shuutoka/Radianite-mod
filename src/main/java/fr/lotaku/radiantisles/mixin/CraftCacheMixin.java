package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.CrafterBlock;
import java.util.Optional;

@Mixin(CrafterBlock.class)
abstract class CraftCacheMixin {
    // Vanilla's static recipe cache is shared between dimensions of one server.
    @Inject(method="getPotentialResults",at=@At("HEAD"),cancellable=true)
    private static void radiant$separate(ServerLevel level,CraftingInput grid,
            CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> result){
        if(IslandChunkGenerator.active(level))
            result.setReturnValue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,level));
    }
}
