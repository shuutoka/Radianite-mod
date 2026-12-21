package fr.lotaku.radiantisles.world;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.util.RandomSource;

/** Per-generator index of accepted starts. Entries hold neither chunks nor live pieces. */
public final class CampAtlas {
    private static final int CAPACITY=4096;
    private record Key(net.minecraft.world.level.ChunkPos chunk,String id){}
    private record Site(String type,BoundingBox bounds,BlockPos marker){}
    private final Map<Key,Site> known=new LinkedHashMap<>(128,.75f,true);

    public void record(RegistryAccess registries,ChunkAccess chunk){
        var starts=chunk.getAllStarts();
        if(starts.isEmpty())return;
        var registry=registries.lookupOrThrow(Registries.STRUCTURE);
        for(var entry:starts.entrySet()){
            var start=entry.getValue();
            if(!start.isValid())continue;
            var key=registry.getKey(entry.getKey());
            if(key==null)continue;
            String name=key.getPath();
            boolean eligible=key.getNamespace().equals("minecraft") &&
                (name.startsWith("abandoned_camp_") || name.startsWith("village_"));
            if(!eligible && !switch(name){
                case "drypond","igloopond","cache","secret" -> key.getNamespace().equals("radiant_isles");
                default -> false;
            })continue;
            var b=start.getBoundingBox();
            var site=new Site(name,new BoundingBox(b.minX(),b.minY(),b.minZ(),b.maxX(),b.maxY(),b.maxZ()),
                    start.getPieces().getFirst().getBoundingBox().getCenter());
            synchronized(known){
                known.put(new Key(chunk.getPos(),key.toString()),site);
                if(known.size()>CAPACITY)known.remove(known.keySet().iterator().next());
            }
        }
    }

    private Site choose(ServerLevel level,BlockPos origin,RandomSource random){
        long limit=(long)BuildTuning.MAPS_CAMPRADIUS*BuildTuning.MAPS_CAMPRADIUS;
        Site camp=null,other=null;
        int alternatives=0;
        synchronized(known){
            for(var site:known.values()){
                var p=site.marker;
                long dx=(long)p.getX()-origin.getX(),dz=(long)p.getZ()-origin.getZ();
                long distance=dx*dx+dz*dz;
                if(distance>limit || distance==0 || site.bounds.isInside(origin) ||
                        !level.getWorldBorder().isWithinBounds(p))continue;
                if(site.type.startsWith("abandoned_camp_")){
                    if(camp==null || distance<limit){camp=site;limit=distance;}
                }else if(camp==null && random.nextInt(++alternatives)==0)other=site;
            }
        }
        return camp!=null?camp:other;
    }

    public ItemStack reward(ServerLevel level,BlockPos origin,RandomSource random){
        var site=choose(level,origin,random);
        if(site==null)return new ItemStack(Items.MAP);
        var p=site.marker;
        boolean camp=site.type.startsWith("abandoned_camp_");
        boolean village=site.type.startsWith("village_");
        var icon=switch(site.type){
            case "village_snowy" -> MapDecorationTypes.SNOWY_VILLAGE;
            case "village_savanna" -> MapDecorationTypes.SAVANNA_VILLAGE;
            case "village_taiga" -> MapDecorationTypes.TAIGA_VILLAGE;
            case "village_desert" -> MapDecorationTypes.DESERT_VILLAGE;
            default -> camp?MapDecorationTypes.ABANDONED_CAMP:village?MapDecorationTypes.PLAINS_VILLAGE:MapDecorationTypes.RED_X;
        };
        var map=new ItemStack(camp?Items.ABANDONED_CAMP_MAP:Items.FILLED_MAP);
        MapItem.applyNewSavedData(level,map,p.getX(),p.getZ(),(byte)2,true,true);
        MapItemSavedData.addTargetDecoration(map,p,"+",icon);
        String title=camp?"Abandoned Camp":village?"Village":Character.toUpperCase(site.type.charAt(0))+site.type.substring(1);
        map.set(DataComponents.ITEM_NAME,Component.literal(title+" Explorer Map"));
        // Intentionally skip the biome preview. Exploration reveals the terrain normally.
        return map;
    }
}
