package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.server.level.ServerPlayer;

@Mixin(ServerRecipeBook.class)
abstract class RecipeBookMixin {
    @Inject(method="sendInitialRecipeBook",at=@At("TAIL"))
    private void radiant$book(ServerPlayer player,CallbackInfo callback){
        if(!GAMEPLAY_ALCHEMYRECIPES || !IslandChunkGenerator.active(player.level()))Alchemy.refresh(player);
    }
}
