package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.MapPreviewContext;
import fr.lotaku.radiantisles.world.WorldgenTrace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExplorationMapFunction.class)
abstract class ExplorationMapMixin {
    // Only the archaeology table is restricted. Trading and other map rewards keep vanilla searches.
    @WrapOperation(method="run",at=@At(value="INVOKE",target=
        "Lnet/minecraft/server/level/ServerLevel;findNearestMapStructure(Lnet/minecraft/core/HolderSet;Lnet/minecraft/core/BlockPos;IZ)Lnet/minecraft/core/BlockPos;"))
    private net.minecraft.core.BlockPos radiant$known(ServerLevel level,
            net.minecraft.core.HolderSet<net.minecraft.world.level.levelgen.structure.Structure> targets,
            net.minecraft.core.BlockPos origin,int radius,boolean skip,Operation<net.minecraft.core.BlockPos> op){
        if(!MapPreviewContext.DRYPOND.isBound())return op.call(level,targets,origin,radius,skip);
        int r=Math.min(25,radius);
        net.minecraft.core.BlockPos best=null;
        var allowed=targets.stream().map(h->h.value()).collect(java.util.stream.Collectors.toSet());
        for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++){
            var chunk=level.getChunkSource().getChunkNow((origin.getX()>>4)+i,(origin.getZ()>>4)+j);
            if(chunk==null)continue;
            for(var entry:chunk.getAllStarts().entrySet()){
                if(!allowed.contains(entry.getKey())||!entry.getValue().isValid())continue;
                var pos=entry.getValue().getBoundingBox().getCenter();
                if(best==null||pos.distSqr(origin)<best.distSqr(origin))best=pos;
            }
        }
        return best;
    }

    @org.spongepowered.asm.mixin.injection.Inject(method="run",at=@At("RETURN"),cancellable=true)
    private void radiant$fallback(ItemStack stack,net.minecraft.world.level.storage.loot.LootContext context,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<ItemStack> ci){
        if(MapPreviewContext.DRYPOND.isBound() && !ci.getReturnValue().has(net.minecraft.core.component.DataComponents.MAP_ID))
            ci.setReturnValue(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
    }

    @WrapOperation(method = "run", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/MapItem;renderBiomePreviewMap(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V"))
    private void radiant$previewWithoutChunkLoads(ServerLevel level, ItemStack stack, Operation<Void> original) {
        if (!(level.getChunkSource().getGenerator() instanceof IslandChunkGenerator islands)) {
            original.call(level, stack);
            return;
        }
        try (var trace = WorldgenTrace.begin("exploration map preview", level.dimension().identifier().toString())) {
            ScopedValue.where(MapPreviewContext.BIOMES, islands.mapBiomeManager(level)).run(() -> original.call(level, stack));
            trace.result("preview rendered");
        }
    }
}
