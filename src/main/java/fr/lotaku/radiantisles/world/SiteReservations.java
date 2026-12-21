package fr.lotaku.radiantisles.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;

/** Local competition between raw proposals. No winner depends on another winner. */
final class SiteReservations {
    private record Grid(IslandStructurePlacement placement,List<Holder<Structure>> entries,boolean sites){}
    private record Key(Structure type,ChunkPos pos){}
    private record Tile(Island host,int x,int z){}
    private record Site(String family,Island host,BoundingBox box,ChunkPos pos){
        Tile tile(){return new Tile(host,Math.floorDiv(box.getCenter().getX(),96),Math.floorDiv(box.getCenter().getZ(),96));}
        boolean lava(){return family.equals("sites/lava_complex");}
        int gap(){
            int span=Math.max(box.getXSpan(),box.getZSpan());
            int familyGap=switch(family){
                case "sites/lava_complex" -> STRUCTURES_LAVAGAP;
                case "sites/treerock","sites/rocky_talus" -> STRUCTURES_ROCKGAP;
                case "sites/pond","sites/drypond","sites/cache","sites/igloopond" -> STRUCTURES_PONDGAP;
                default -> STRUCTURES_NATURALGAP;
            };
            return Math.max(familyGap,span>=24 && !lava()?STRUCTURES_LARGEGAP:span/2);
        }
        long rank(){
            long hash=coordinateHash(host.noiseSeed()^family.hashCode(),pos.x(),pos.z());
            return (hash>>>1) | (family.equals("sites/cache")||family.equals("sites/secret")?Long.MIN_VALUE:0L);
        }
    }
    private static final Comparator<Site> ORDER=Comparator.comparingLong(Site::rank)
        .thenComparing(Site::family).thenComparingInt(s->s.pos.x()).thenComparingInt(s->s.pos.z());
    private static final class Probe { Site raw; }
    private final ThreadLocal<Probe> preview=new ThreadLocal<>();
    private final List<Grid> grids=new ArrayList<>();
    private final Cache<Key,List<BoundingBox>> plans=CacheBuilder.newBuilder().maximumSize(512).build();
    private final Cache<Key,Optional<Site>> sites=CacheBuilder.newBuilder().maximumSize(2048).build();
    private final Cache<Tile,Integer> limits=CacheBuilder.newBuilder().maximumSize(512).build();

    SiteReservations(List<Holder<StructureSet>> sets){
        for(var h:sets){
            if(!(h.value().placement() instanceof IslandStructurePlacement p))continue;
            var entries=h.value().structures().stream().map(StructureSet.StructureSelectionEntry::structure)
                .filter(s->IslandStructurePlacement.isSite(s.value())||priority(s)).toList();
            if(!entries.isEmpty())grids.add(new Grid(p,entries,IslandStructurePlacement.isSite(entries.getFirst().value())));
        }
        grids.sort(Comparator.comparing(Grid::sites));
    }
    private static boolean priority(Holder<Structure> h){
        if(IslandStructurePlacement.isVillage(h))return true;
        return h.unwrapKey().map(k->switch(k.identifier().toString()){
            case "minecraft:mansion","minecraft:pillager_outpost","minecraft:desert_pyramid",
                 "minecraft:jungle_pyramid","minecraft:monument","minecraft:igloo","minecraft:swamp_hut" -> true;
            default -> false;
        }).orElse(false);
    }
    static boolean near(BoundingBox a,BoundingBox b,int gap,int below,int above){
        if(a.maxY()+above<b.minY() || a.minY()-below>b.maxY())return false;
        int dx=Math.max(0,Math.max(a.minX()-b.maxX(),b.minX()-a.maxX())-1);
        int dz=Math.max(0,Math.max(a.minZ()-b.maxZ(),b.minZ()-a.maxZ())-1);
        return (long)dx*dx+(long)dz*dz<(long)gap*gap;
    }
    private int capacity(IslandChunkGenerator gen,Tile tile){
        return IslandField.memo(limits,tile,()->{
            int usable=0;
            for(int i=8;i<96;i+=16)for(int j=8;j<96;j+=16){
                var c=gen.terrainIndex().columnOn(tile.host,tile.x*96+i,tile.z*96+j);
                if(c!=null && c.groundY()-c.bottomY()>=5 && c.topY()-c.groundY()<=1)usable+=256;
            }
            return Math.max(1,(usable+STRUCTURES_AREAPERSITE-1)/STRUCTURES_AREAPERSITE);
        });
    }
    private StructureStart generate(IslandChunkGenerator gen,Structure.GenerationContext ctx,Holder<Structure> h,ChunkPos pos){
        var type=h.value();
        return gen.projectStructure(type,pos,()->type.generate(h,Level.OVERWORLD,ctx.registryAccess(),gen,
            ctx.biomeSource(),ctx.climateSampler(),ctx.randomState(),ctx.structureTemplateManager(),ctx.seed(),
            pos,0,ctx.heightAccessor(),type.biomes()::contains));
    }
    boolean conflicts(IslandChunkGenerator gen,Structure.GenerationContext ctx,BoundingBox box,String family,Island host){
        var self=new Site(family,host,box,ctx.chunkPos());
        var probe=preview.get();
        if(probe!=null){probe.raw=self;return false;}
        int earlier=0;
        var tile=self.tile();
        for(var grid:grids){
            var p=grid.placement;
            // Each shipped site extends less than 32 blocks from its start center.
            int span=p.spacing()*16,r=grid.sites?104:144+Math.max(STRUCTURES_VILLAGEBUFFER,self.lava()?STRUCTURES_LAVAGAP:0);
            for(int gx=Math.floorDiv(box.minX()-r,span);gx<=Math.floorDiv(box.maxX()+r,span);gx++)
                for(int gz=Math.floorDiv(box.minZ()-r,span);gz<=Math.floorDiv(box.maxZ()+r,span);gz++){
                    var pos=p.getPotentialStructureChunk(ctx.seed(),gx*p.spacing(),gz*p.spacing());
                    int x=pos.getMiddleBlockX(),z=pos.getMiddleBlockZ();
                    if(x<box.minX()-r || x>box.maxX()+r || z<box.minZ()-r || z>box.maxZ()+r
                            || !p.applyAdditionalChunkRestrictions(pos.x(),pos.z(),ctx.seed()))continue;
                    for(var holder:grid.entries){
                        var type=holder.value();
                        if(!gen.couldHostVillageBiome(pos,type))continue;
                        var key=new Key(type,pos);
                        if(grid.sites){
                            var pool=((JigsawStructure)type).getStartPool().unwrapKey().orElseThrow().identifier().getPath();
                            if(pos.equals(self.pos) && pool.equals(family))continue;
                            var other=IslandField.memo(sites,key,()->{
                                var capture=new Probe();preview.set(capture);
                                try{
                                    var start=generate(gen,ctx,holder,pos);
                                    return start.isValid()?Optional.ofNullable(capture.raw):Optional.<Site>empty();
                                }finally{preview.remove();}
                            }).orElse(null);
                            if(other==null || ORDER.compare(other,self)>=0)continue;
                            boolean same=host.equals(other.host);
                            int vertical=self.lava()||other.lava()?14:5;
                            if(near(box,other.box,Math.max(self.gap(),other.gap()),vertical,vertical))return true;
                            if(same && tile.equals(other.tile()) && ++earlier>=capacity(gen,tile))return true;
                            continue;
                        }
                        boolean village=IslandStructurePlacement.isVillage(holder);
                        var pieces=IslandField.memo(plans,key,()->{
                            var start=generate(gen,ctx,holder,pos);
                            if(!start.isValid())return List.<BoundingBox>of();
                            return start.getPieces().stream().map(piece->{
                                var b=piece.getBoundingBox();
                                if(!village)return b;
                                int down=STRUCTURES_SUPPORTDEPTH;
                                return new BoundingBox(b.minX(),b.minY()-down,b.minZ(),b.maxX(),b.maxY()+4,b.maxZ());
                            }).toList();
                        });
                        boolean pond=family.equals("sites/pond");
                        int margin=self.lava()?STRUCTURES_LAVAGAP:village?(pond?3:STRUCTURES_VILLAGEBUFFER):3;
                        for(var piece:pieces)if(near(box,piece,margin,4,self.lava()?24:4))return true;
                        if(village && !pond && !pieces.isEmpty() && near(box,BoundingBox.encapsulatingBoxes(pieces).orElseThrow(),margin,3,3))return true;
                    }
                }
        }
        return false;
    }
}
