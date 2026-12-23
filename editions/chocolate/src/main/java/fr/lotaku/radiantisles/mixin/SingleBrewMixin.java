package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;

@Mixin(BrewingStandBlockEntity.class)
abstract class SingleBrewMixin {
    // Menu slots already cap insertion at one. Reject malformed or externally overfilled stands.
    @Inject(method="isBrewable",at=@At("HEAD"),cancellable=true)
    private static void radiant$one(ServerLevel level,BrewingStandBlockEntity stand,CallbackInfoReturnable<Boolean> result){
        if(IslandChunkGenerator.active(level))for(int i=0;i<3;i++)
            if(stand.getItem(i).getCount()>1){result.setReturnValue(false);return;}
    }

    @Inject(method="doBrew",at=@At("TAIL"))
    private static void radiant$output(ServerLevel level,BlockPos pos,BrewingStandBlockEntity stand,CallbackInfo ci){
        for(int i=0;i<3;i++)PotionStacks.prepare(level,stand.getItem(i));
    }
}
