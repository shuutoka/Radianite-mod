package fr.lotaku.radiantisles.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;

/** Small template decorations. Keep every write, including template air, inside the decorating chunk. */
final class Glowshrooms {
    static final List<String> TYPES=List.of("bigmush","flatmush","mushlight1","mushlight2","mushlight3","mushlight4");
    record Patch(BlockPos base,Island host,long key){}
    private static final Cache<StructureStart,Optional<Patch>> BONUS=CacheBuilder.newBuilder().weakKeys().maximumSize(512).build();
    private static boolean village(Structure s){
        return s instanceof JigsawStructure j && j.getStartPool().unwrapKey()
            .map(k->k.identifier().getPath().contains("village/")).orElse(false);
    }
    private static boolean reserved(StructureStart start,BlockPos p){
        var box=new BoundingBox(p.getX()-1,p.getY(),p.getZ()-1,p.getX()+1,p.getY()+3,p.getZ()+1);
        for(var piece:start.getPieces())
            if(SiteReservations.near(box,piece.getBoundingBox(),3,6,STRUCTURES_SUPPORTDEPTH))return true;
        return false;
    }
    static boolean shaded(IslandField.Index idx,Island island,int x,int y,int z){
        var floor=idx.columnOn(island,x,z);
        if(floor==null || floor.topY()!=y-1 || floor.groundY()!=y-1)return false;
        boolean shade=false;
        for(var c:idx.columns(x,z)){
            if(c.topY()<y)continue;
            if(c.bottomY()<y+5 || c.island().equals(island))return false;
            shade=true;
        }
        return shade;
    }
    private static Patch candidate(IslandField.Index idx,int x,int z,long key,StructureStart village){
        if((x&15)<2 || (x&15)>13 || (z&15)<2 || (z&15)>13)return null;
        for(var col:idx.columns(x,z)){
            var host=col.island();int y=col.groundY()+1;
            if(!shaded(idx,host,x,y,z))continue;
            var p=new BlockPos(x,y,z);
            if(village!=null && (Math.abs(village.getPieces().getFirst().getBoundingBox().minY()-y)>10
                    || reserved(village,p)))continue;
            boolean flat=true;
            for(int i=-1;i<=1 && flat;i++)for(int j=-1;j<=1;j++)
                if(!shaded(idx,host,x+i,y,z+j)){flat=false;break;}
            if(flat)return new Patch(p,host,key);
        }
        return null;
    }
    private static Optional<Patch> bonus(IslandField.Index idx,StructureStart village){
        var cp=village.getChunkPos();
        long seed=coordinateHash(idx.seed^0x5ab311L,cp.x(),cp.z());
        var rng=RandomSource.create(seed);
        if(rng.nextInt(100)>=GLOWSHROOMS_VILLAGEPERCENT)return Optional.empty();
        var box=village.getBoundingBox();
        for(int i=0;i<80;i++){
            int x=box.minX()+rng.nextInt(box.getXSpan()),z=box.minZ()+rng.nextInt(box.getZSpan());
            var patch=candidate(idx,x,z,seed,village);
            if(patch!=null)return Optional.of(patch);
        }
        return Optional.empty();
    }
    static void decorate(IslandChunkGenerator gen,WorldGenLevel level,StructureManager manager,ChunkPos cp){
        var idx=gen.terrainIndex();
        long key=coordinateHash(idx.seed^0x4f601fL,cp.x(),cp.z());
        Patch patch=null;
        if(GLOWSHROOMS_VILLAGEPERCENT>0){
            for(var start:manager.startsForStructure(cp.x(),cp.z(),Glowshrooms::village)){
                var selected=IslandField.memo(BONUS,start,()->bonus(idx,start)).orElse(null);
                if(selected!=null && selected.base.getX()>>4==cp.x() && selected.base.getZ()>>4==cp.z()
                        && (patch==null||selected.key<patch.key))patch=selected;
            }
        }
        boolean extra=patch!=null;
        if(!extra){
            if(unitDouble(key)*100>=GLOWSHROOMS_SITEPERCENT)return;
            var rng=RandomSource.create(key);
            for(int i=0;i<10 && patch==null;i++)
                patch=candidate(idx,cp.getMinBlockX()+2+rng.nextInt(12),cp.getMinBlockZ()+2+rng.nextInt(12),key,null);
        }
        if(patch==null)return;
        var starts=manager.startsForStructure(cp.x(),cp.z(),s->true);
        var random=RandomSource.create(patch.key^0x51A7L);
        int target=extra?2+random.nextInt(2):1+(random.nextInt(4)==0?1:0);
        var used=new ArrayList<BlockPos>();
        for(int i=0;i<9 && used.size()<target;i++){
            var p=i==0?patch.base:patch.base.offset(random.nextInt(13)-6,0,random.nextInt(13)-6);
            if((p.getX()>>4)!=cp.x()||(p.getZ()>>4)!=cp.z())continue;
            if(i!=0){
                var neighbor=candidate(idx,p.getX(),p.getZ(),patch.key,null);
                if(neighbor==null || !neighbor.host.equals(patch.host) || Math.abs(neighbor.base.getY()-p.getY())>1)continue;
                p=neighbor.base;
            }
            boolean clear=true;
            for(var other:used)if(other.distSqr(p)<16)clear=false;
            for(var start:starts)if(reserved(start,p))clear=false;
            if(!clear)continue;
            var id=Identifier.fromNamespaceAndPath("radiant_isles",TYPES.get(random.nextInt(TYPES.size())));
            var t=level.getLevel().getStructureTemplateManager().get(id).orElse(null);
            if(t==null || t.getSize().getX()!=3 || t.getSize().getZ()!=3 || t.getSize().getY()>4)continue;
            var origin=p.offset(-1,0,-1);
            for(int x=0;x<3 && clear;x++)for(int z=0;z<3;z++){
                var foot=origin.offset(x,-1,z);
                if(!level.getBlockState(foot).isFaceSturdy(level,foot,Direction.UP))clear=false;
                for(int h=1;h<=t.getSize().getY();h++){
                    var old=level.getBlockState(foot.above(h));
                    if(!old.isAir() && !old.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS))clear=false;
                }
            }
            if(!clear)continue;
            var settings=new StructurePlaceSettings().setRotation(Rotation.getRandom(random))
                .setRotationPivot(new BlockPos(1,0,1)).setKnownShape(true);
            if(t.placeInWorld(level,origin,origin,settings,random,2))used.add(p);
        }
    }
}
