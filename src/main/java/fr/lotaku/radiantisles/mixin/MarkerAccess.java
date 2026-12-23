package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;

@Mixin(net.minecraft.world.entity.decoration.ArmorStand.class)
public interface MarkerAccess {
    @org.spongepowered.asm.mixin.gen.Invoker("setMarker")
    void radiant$marker(boolean marker);
}
