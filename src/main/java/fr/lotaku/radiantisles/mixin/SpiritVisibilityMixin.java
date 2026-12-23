package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.allay.Allay;
/** Use vanilla's translucent friendly-invisibility rendering on the marked Allay only. */
@Mixin(Entity.class)
abstract class SpiritVisibilityMixin {
    @Inject(method="isInvisibleTo",at=@At("HEAD"),cancellable=true)
    private void radiant$visible(Player player,CallbackInfoReturnable<Boolean> result){
        if((Object)this instanceof Allay a && a.isInvisible() && a.isCurrentlyGlowing() && a.getCustomName()!=null
                && a.getCustomName().getContents() instanceof TranslatableContents text
                && text.getKey().equals("entity.radiant_isles.guardian"))result.setReturnValue(false);
    }
}
