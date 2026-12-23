package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

@Mixin(PlayerAdvancements.class)
abstract class EmberUnlockMixin {
    @Shadow private ServerPlayer player;

    @Inject(method="award",at=@At("HEAD"),cancellable=true)
    private void radiant$unlock(AdvancementHolder entry,String criterion,CallbackInfoReturnable<Boolean> callback) {
        if (fr.lotaku.radiantisles.world.Alchemy.locked(entry.id(),player.level())) callback.setReturnValue(false);
    }
}
