package fr.lotaku.radiantisles.world.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** All aquatic pieces fit inside one chunk. Recheck after earlier structures and before any writes. */
@Mixin(PoolElementStructurePiece.class)
abstract class AquaticPieceMixin {
    @Inject(method="postProcess",at=@At("HEAD"),cancellable=true)
    private void radiant$water(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot,CallbackInfo ci){
        var piece=(PoolElementStructurePiece)(Object)this;
        if(!(generator instanceof fr.lotaku.radiantisles.world.IslandChunkGenerator))return;
        if(!(piece.getElement() instanceof SinglePoolElement pool))return;
        var id=((PoolTemplateAccess)pool).radiant$template().left().orElse(null);
        if(id==null || !id.getNamespace().equals("radiant_isles"))return;
        String name=id.getPath().replace("variants/","");
        fr.lotaku.radiantisles.world.GroundFit.blend(level,piece,clip,name);
        if(!name.startsWith("floating_plants"))return;
        var b=piece.getBoundingBox();
        for(int x=b.minX();x<=b.maxX();x++)for(int z=b.minZ();z<=b.maxZ();z++){
            var p=new BlockPos(x,b.minY(),z);
            var state=level.getBlockState(p);
            if(!clip.isInside(p)||!state.is(Blocks.WATER)||!state.getFluidState().isSource()
                    || !level.isEmptyBlock(p.above())||!level.isEmptyBlock(p.above(2))||!level.isEmptyBlock(p.above(3))){
                ci.cancel();return;
            }
        }
    }

    @Inject(method="postProcess",at=@At("TAIL"))
    private void radiant$talus(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot,CallbackInfo ci){
        var piece=(PoolElementStructurePiece)(Object)this;
        if(!(generator instanceof fr.lotaku.radiantisles.world.IslandChunkGenerator gen)
                || !(piece.getElement() instanceof SinglePoolElement pool))return;
        var id=((PoolTemplateAccess)pool).radiant$template().left().orElse(null);
        if(id!=null && id.getNamespace().equals("radiant_isles") &&
            (id.getPath().equals("variants/rocky_talus")||id.getPath().equals("variants/rocky_talus_crystal")))
            fr.lotaku.radiantisles.world.GroundFit.blendTalus(gen,level,piece,clip,id);
    }
}
