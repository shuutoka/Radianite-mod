package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import java.util.Collection;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.server.level.ServerPlayer;

@Mixin(ServerPlayer.class)
abstract class RecipeGrantMixin {
    @ModifyVariable(method="awardRecipes",at=@At("HEAD"),argsOnly=true)
    private Collection<RecipeHolder<?>> radiant$grant(Collection<RecipeHolder<?>> recipes){
        var level=((ServerPlayer)(Object)this).level();
        return recipes.stream().filter(h->!Alchemy.locked(h.id().identifier(),level)).toList();
    }
}
