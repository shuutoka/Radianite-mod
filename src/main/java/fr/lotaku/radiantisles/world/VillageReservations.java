package fr.lotaku.radiantisles.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** One-way reservations: villages can retry layouts, protected landmarks never query villages. */
final class VillageReservations {
    private record Grid(RandomSpreadStructurePlacement placement,List<Holder<Structure>> types){}
    private record Key(Structure type,ChunkPos pos){}
    private final ChunkGeneratorStructureState state;
    private final List<Grid> grids=new ArrayList<>();
    private final Cache<Key,List<BoundingBox>> previews=CacheBuilder.newBuilder().maximumSize(512).build();

    VillageReservations(ChunkGeneratorStructureState state){
        this.state=state;
        for(var set:state.possibleStructureSets()){
            if(!(set.value().placement() instanceof RandomSpreadStructurePlacement p))continue;
            var types=set.value().structures().stream().map(StructureSet.StructureSelectionEntry::structure)
                .filter(h->!IslandStructurePlacement.isVillage(h) && h.unwrapKey().map(k->
                    k.identifier().getNamespace().equals("minecraft") && protectedType(k.identifier().getPath())).orElse(false))
                .toList();
            if(!types.isEmpty())grids.add(new Grid(p,types));
        }
    }

    static boolean protectedType(String path){
        return path.startsWith("ruined_portal") || path.startsWith("abandoned_camp_") || switch(path){
            case "desert_pyramid","jungle_pyramid","igloo","swamp_hut","mansion","pillager_outpost",
                 "monument","shipwreck","shipwreck_beached","ocean_ruin_cold","ocean_ruin_warm","trail_ruins" -> true;
            default -> false;
        };
    }

    static boolean intersects(BoundingBox part,BoundingBox landmark){
        return part.maxX()+3>=landmark.minX() && part.minX()-3<=landmark.maxX()
            && part.maxZ()+3>=landmark.minZ() && part.minZ()-3<=landmark.maxZ()
            && part.maxY()+4>=landmark.minY() && part.minY()-Math.max(6,BuildTuning.STRUCTURES_SUPPORTDEPTH)<=landmark.maxY();
    }

    boolean conflicts(IslandChunkGenerator gen,Structure.GenerationContext ctx,StructureStart village){
        var box=village.getBoundingBox();
        for(var grid:grids){
            var p=grid.placement;
            // Vanilla reference radius, including the offset of the origin within its chunk.
            int span=p.spacing()*16,r=144;
            for(int gx=Math.floorDiv(box.minX()-r,span);gx<=Math.floorDiv(box.maxX()+r,span);gx++)
                for(int gz=Math.floorDiv(box.minZ()-r,span);gz<=Math.floorDiv(box.maxZ()+r,span);gz++){
                    var pos=p.getPotentialStructureChunk(ctx.seed(),gx*p.spacing(),gz*p.spacing());
                    if(!p.isStructureChunk(state,pos.x(),pos.z()) || !gen.couldHostStructure(pos))continue;
                    for(var h:grid.types){
                        var boxes=IslandField.memo(previews,new Key(h.value(),pos),()->preview(gen,ctx,h,pos));
                        for(var other:boxes)for(var piece:village.getPieces())
                            if(intersects(piece.getBoundingBox(),other))return true;
                    }
                }
        }
        return false;
    }

    private static List<BoundingBox> preview(IslandChunkGenerator gen,Structure.GenerationContext ctx,
                                              Holder<Structure> h,ChunkPos pos){
        var type=h.value();
        var start=gen.projectStructure(type,pos,()->type.generate(h,Level.OVERWORLD,ctx.registryAccess(),gen,
            ctx.biomeSource(),ctx.climateSampler(),ctx.randomState(),ctx.structureTemplateManager(),ctx.seed(),
            pos,0,ctx.heightAccessor(),type.biomes()::contains));
        if(!start.isValid() || !gen.isSupportedStart(type,ctx.registryAccess(),start))return List.of();
        String id=h.unwrapKey().orElseThrow().identifier().getPath();
        boolean portal=id.startsWith("ruined_portal");
        var result=new ArrayList<BoundingBox>();
        for(var piece:start.getPieces()){
            var b=piece.getBoundingBox();
            // Scattered pieces can settle onto terrain during postProcess, after start creation.
            if(id.endsWith("_pyramid") || id.equals("swamp_hut")){
                var mid=b.getCenter();
                var field=gen.terrainIndex();
                var col=field.hostSurface(mid.getX(),mid.getZ(),c->
                    type.biomes().stream().anyMatch(biome->biome.is(field.biome(c.island()))));
                if(col!=null)b=new BoundingBox(b.minX(),col.groundY()-6,b.minZ(),b.maxX(),
                        col.groundY()+b.getYSpan()+3,b.maxZ());
            }
            result.add(b.inflatedBy(portal?5:1));
        }
        return List.copyOf(result);
    }
}
