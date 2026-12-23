package fr.lotaku.radiantisles.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

/** The verified bamboo door opens west into a two-block passage in the V2 template. */
final class SecretAccess {
    static PoolElementStructurePiece plan(Structure.GenerationContext c, IslandChunkGenerator gen,
                                           IslandGeometry.Island host, BlockPos origin, Rotation turn){
        var index=gen.terrainIndex();
        // Keep the existing floor at local 4,0,8. The first stair replaces only the natural
        // skin at x=3; the door, trap and interior are outside this piece.
        var start=new BlockPos(4,0,8).rotate(turn).offset(origin);
        for(int step=0;step<=18;step++){
            var p=new BlockPos(4-step,Math.max(0,step-1),8).rotate(turn).offset(origin);
            var col=index.columnOn(host,p.getX(),p.getZ());
            if(col==null||col.topY()!=col.groundY())return null;
            var base=gen.getBaseColumn(p.getX(),p.getZ(),c.heightAccessor(),c.randomState());
            if(!base.getBlock(p.getY()-1).isSolid())return null;
            for(int dy=0;dy<=3;dy++)if(!base.getBlock(p.getY()+dy).getFluidState().isEmpty())return null;
            var next=new BlockPos(3-step,0,8).rotate(turn).offset(origin);
            var land=index.columnOn(host,next.getX(),next.getZ());
            if(land==null || land.topY()!=land.groundY() ||
               land.groundY()<p.getY() || land.groundY()>p.getY()+1)continue;
            var landing=gen.getBaseColumn(next.getX(),next.getZ(),c.heightAccessor(),c.randomState());
            if(!landing.getBlock(land.groundY()).isSolid()||!landing.getBlock(land.groundY()+1).isAir()
                ||!landing.getBlock(land.groundY()+2).isAir())continue;
            // Do not end under an overhanging second island or inside the template's outer skin.
            if(index.columns(next.getX(),next.getZ()).stream().anyMatch(a->!a.island().equals(host)
                    && a.bottomY()<=land.groundY()+3 && a.topY()>land.groundY()))continue;
            if(step==0)continue;
            var element=StructurePoolElement.single("radiant_isles:variants/secret/access_"+step)
                .apply(StructureTemplatePool.Projection.RIGID);
            var rotation=turn.getRotated(Rotation.CLOCKWISE_180);
            var manager=c.structureTemplateManager();
            var box=element.getBoundingBox(manager,start,rotation);
            return new PoolElementStructurePiece(manager,element,start,0,rotation,box,LiquidSettings.IGNORE_WATERLOGGING);
        }
        return null;
    }
    private SecretAccess(){}
}
