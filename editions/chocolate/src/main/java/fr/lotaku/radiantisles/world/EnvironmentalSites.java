package fr.lotaku.radiantisles.world;

import java.util.Optional;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

/** Plan against the same island columns as terrain, without loading neighboring chunks. */
final class EnvironmentalSites {
    // Occupied Y=0 contacts in the 9 by 11 Tree Rock template (x*11+z).
    private static final int[] ROOTS={2,4,9,14,17,19,20,21,22,24,25,26,29,30,34,35,36,37,42,45,46,49,51,53,54,65,67,69,77,81,84,85,91,93,95};
    static boolean owns(String family){
        return switch(family){
            case "sites/lava_complex","sites/treerock","sites/rocky_talus","sites/floating_plants" -> true;
            default -> false;
        };
    }

    static Optional<Structure.GenerationStub> plan(Structure.GenerationContext ctx,IslandChunkGenerator gen,
            StructurePoolElement element,Rotation rot,BoundingBox bounds,String family,String id,StructurePoolElement crystal){
        boolean water=family.endsWith("floating_plants"),lava=family.endsWith("lava_complex");
        boolean large=id.endsWith("/lavacomplex"),tree=family.endsWith("treerock");
        var idx=gen.terrainIndex();
        var manager=ctx.structureTemplateManager();
        var cp=ctx.chunkPos();
        boolean caveFirst=lava && ctx.random().nextBoolean();
        int roll=ctx.random().nextInt(100);
        for(int turn=0;turn<(large?4:1);turn++){
        if(turn>0){
            rot=rot.getRotated(Rotation.CLOCKWISE_90);
            bounds=element.getBoundingBox(manager,BlockPos.ZERO,rot);
        }
        for(int[] probe:new int[][]{{0,0},{-3,3},{3,-3},{-3,-3},{3,3}}){
            int x=cp.getMiddleBlockX()+probe[0],z=cp.getMiddleBlockZ()+probe[1];
            var shift=new BlockPos(x-bounds.getCenter().getX(),0,z-bounds.getCenter().getZ());
            var box=bounds.moved(shift.getX(),0,shift.getZ());
            for(var host:idx.columns(x,z)){
                boolean cherry=idx.biome(host.island()).toString().equals("minecraft:cherry_grove");
                if(cherry && tree)continue;
                var selected=cherry && family.endsWith("rocky_talus")?crystal:element;
                if(selected==null)continue;
                if(water!=(host.topY()>host.groundY()))continue;
                if(tree || family.endsWith("rocky_talus")){
                    if(!ctx.validBiome().test(ctx.biomeResolver().getNoiseBiome(x>>2,host.topY()>>2,z>>2)))continue;
                    var terrain=IslandGeometry.TerrainProfile.forBiome(host.island().biomeId());
                    if(terrain==IslandGeometry.TerrainProfile.DESERT || terrain==IslandGeometry.TerrainProfile.BADLANDS
                            || terrain==IslandGeometry.TerrainProfile.SAVANNA)continue;
                }
                if(water && roll>=chance(idx,host,x,z,id))continue;
                var anchor=large?new BlockPos(15,0,10).rotate(rot).offset(shift):new BlockPos(x,0,z);
                var center=idx.columnOn(host.island(),anchor.getX(),anchor.getZ());
                if(center==null)continue;
                int ground=center.groundY();
                // Use the highest outlet contact instead of burying the spillway on a slight slope.
                if(large){
                    int lip=ground;
                    for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                        var contact=idx.columnOn(host.island(),anchor.getX()+dx,anchor.getZ()+dz);
                        if(contact!=null)lip=Math.max(lip,contact.groundY());
                    }
                    if(lip-ground<=1)ground=lip;
                }
                for(int pass=0;pass<(lava?2:1);pass++){
                    boolean cave=lava && (pass==0)==caveFirst;
                    int y=water?host.topY():ground+(tree?1:large?-3:0);
                    if(cave){
                        var rock=gen.siteColumn(center,anchor.getX(),anchor.getZ());
                        int floor=ground-bounds.getYSpan()-4;
                        while(floor>center.bottomY()+6 && !(rock.apply(floor).isSolid()
                                && rock.apply(floor+1).isAir() && rock.apply(floor+2).isAir()))floor--;
                        if(floor<=center.bottomY()+6)continue;
                        y=floor-(large?3:0);
                    }
                    var origin=shift.atY(y);
                    var actual=selected.getBoundingBox(manager,origin,rot);
                    if(actual.maxY()>ctx.heightAccessor().getMaxY())continue;
                    if(!fits(gen,host,actual,origin,rot,water,tree,lava,large,cave))continue;

                    var piece=new PoolElementStructurePiece(manager,selected,origin,selected.getGroundLevelDelta(),rot,
                        actual,LiquidSettings.IGNORE_WATERLOGGING);
                    var stub=new Structure.GenerationStub(new BlockPos(x,y,z),builder->builder.addPiece(piece));
                    if(ctx.isValidBiome(stub))return gen.conflicts(ctx,actual,family,host.island())
                            ?Optional.empty():Optional.of(stub);
                }
            }
        }
        }
        return Optional.empty();
    }
    // One roll per family attempt. Local shoreline samples only; no neighboring chunk loads.
    private static int chance(IslandField.Index idx,IslandGeometry.IslandColumn host,int x,int z,String id){
        var island=host.island();
        boolean sea=IslandGeometry.TerrainProfile.forBiome(island.biomeId())==IslandGeometry.TerrainProfile.OCEAN;
        if(sea && (!AQUATIC_OCEANENABLED || !AQUATIC_OCEANCROPS && id.endsWith("_crop")
                || !AQUATIC_FROZENENABLED && IslandChunkGenerator.isFrozenOcean(island.biomeId())))return 0;
        if(!sea && host.riverWater())return AQUATIC_RIVERPERCENT;
        int near=0;
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            if(dx==0 && dz==0)continue;
            var col=idx.columnOn(island,x+dx*(sea?14:7),z+dz*(sea?14:7));
            if(col!=null && col.groundY()>=host.topY())near++;
        }
        if(sea)return near>0?AQUATIC_COASTPERCENT:AQUATIC_OPENOCEANPERCENT;
        return near>=4?AQUATIC_PONDPERCENT:AQUATIC_LAKEPERCENT;
    }
    private static boolean fits(IslandChunkGenerator gen,IslandGeometry.IslandColumn host,BoundingBox b,
            BlockPos origin,Rotation rot,boolean water,boolean tree,boolean lava,boolean large,boolean cave){
        int y=b.minY(),highBank=0,rocky=0;
        // The reservoir sits near (8,9,10), above the low outlet at (15,3,10).
        if(large && !cave){
            var bank=new BlockPos(8,0,10).rotate(rot).offset(origin);
            var ridge=gen.terrainIndex().columnOn(host.island(),bank.getX(),bank.getZ());
            if(ridge==null || ridge.groundY()<y+5)return false;
        }
        var idx=gen.terrainIndex();
        Rotation inverse=switch(rot){
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> rot;
        };
        for(int x=b.minX();x<=b.maxX();x++)for(int z=b.minZ();z<=b.maxZ();z++){
            var col=idx.columnOn(host.island(),x,z);
            if(col==null || !water && col.riverWater())return false;
            if(water){
                if(col.topY()!=y || col.groundY()>=y)return false;
                var state=gen.siteColumn(col,x,z).apply(y);
                if(!state.is(Blocks.WATER)||!state.getFluidState().isSource())return false;
                for(var other:idx.columns(x,z))if(other.bottomY()<=y+4 && other.topY()>y)return false;
                continue;
            }
            if(col.topY()!=col.groundY() || col.bottomY()>y-3)return false;
            int rise=col.groundY()-y;
            if(tree){
                for(var other:idx.columns(x,z))if(other.bottomY()<=b.maxY() && other.topY()>=y+1)return false;
                var local=new BlockPos(x-origin.getX(),0,z-origin.getZ()).rotate(inverse);
                if(java.util.Arrays.binarySearch(ROOTS,local.getX()*11+local.getZ())<0){
                    if(rise>0 || rise< -3)return false;
                    continue;
                }
                if(rise < -2 || rise>0)return false;
                var soil=gen.siteColumn(col,x,z);
                var support=soil.apply(Math.min(col.groundY(),y-1));
                if(!support.is(net.minecraft.tags.BlockTags.DIRT) && !support.is(Blocks.GRASS_BLOCK)
                        && !support.is(Blocks.PODZOL) && !support.is(Blocks.MOSS_BLOCK))return false;
                continue;
            }
            if(large)for(var other:idx.columns(x,z))
                if(!other.island().equals(host.island()) && other.bottomY()<=b.maxY()+1 && other.topY()>=y)return false;
            if(!cave && (rise < -1 || rise>(tree?0:large?12:2)))return false;
            if(cave && rise<b.getYSpan()+1)return false;
            var rock=gen.siteColumn(col,x,z);
            if(!rock.apply(y-1).isSolid() || !rock.apply(y-2).isSolid())return false;
            if(rock.apply(col.groundY()).is(Blocks.STONE)||rise!=0)rocky++;
            if(lava){
                var local=new BlockPos(x-origin.getX(),0,z-origin.getZ()).rotate(inverse);
                int u=local.getX(),v=local.getZ();
                if(large && u>=4 && u<=10 && v>=8 && v<=13){
                    if(!rock.apply(y+3).isSolid())return false;
                    if(rock.apply(y+5).isSolid())highBank++;
                }
                if(large && cave && u>=13 && u<=18 && v>=8 && v<=12){
                    for(int j=4;j<=6;j++)if(!rock.apply(y+j).isAir())return false;
                }
                if(large && u>=14 && u<=16 && v>=9 && v<=11 && !rock.apply(y+4).isAir())return false;
                if(!large && u>=5 && u<=9 && v>=4 && v<=8 && !rock.apply(y+1).isAir())return false;
                for(int j=y;j<=b.maxY();j++)if(!rock.apply(j).getFluidState().isEmpty())return false;
            }
        }
        return large?highBank>=14:water||tree||lava||rocky>=4;
    }
}
