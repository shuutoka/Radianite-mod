package fr.lotaku.radiantisles.world;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.util.RandomSource;
import static fr.lotaku.radiantisles.world.BuildTuning.*;

/** One plan per start. Only synchronous vanilla assembly sees the socket budget. */
public final class AdaptiveVillage {
    public static final ScopedValue<AdaptiveVillage> CURRENT=ScopedValue.newInstance();
    private final IslandField.Index index;
    private final IslandGeometry.Island host;
    private final Map<Long,Integer> ground=new HashMap<>();
    private final Map<BoundingBox,Boolean> plots=new HashMap<>();
    private final int area,goal;
    private boolean preferFrontage;
    private int sockets,accepted,rejected,collisions,bonus;
    private final Map<StructurePoolElement,Integer> frontage=new IdentityHashMap<>();
    private net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates;
    private RandomSource rng;

    public AdaptiveVillage(IslandChunkGenerator gen,ChunkPos pos,int radius,long seed,net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager manager){
        templates=manager;
        index=gen.terrainIndex();
        int x=pos.getMiddleBlockX(),z=pos.getMiddleBlockZ();
        host=gen.villageHost(pos);
        int cells=0;
        if(enabled())for(int i=-radius+4;i<=radius-4;i+=10)for(int j=-radius+4;j<=radius-4;j+=10){
            int low=999,high=-999;
            for(int dx=-4;dx<=4;dx+=8)for(int dz=-4;dz<=4;dz+=8){
                int y=height(x+i+dx,z+j+dz);
                low=Math.min(low,y);high=Math.max(high,y);
            }
            if(low>-999 && high-low<=VILLAGES_SLOPE)cells++;
        }
        area=100*cells;
        int tier=area<1100?VILLAGES_HAMLET:area<3200?VILLAGES_SMALL:area<9000?VILLAGES_MEDIUM:VILLAGES_LARGE;
        int variation=88+Math.floorMod(IslandGeometry.coordinateHash(seed,x,z),25);
        goal=Math.clamp((tier*variation*VILLAGES_DENSITY+5000)/10000,1,36);
    }
    public boolean enabled(){return VILLAGES_ADAPTIVE && host!=null;}
    public int target(int original){return enabled()?goal:original;}
    public boolean room(){return enabled() && area>=1100 && VILLAGES_ATTEMPTS>0;}
    public int controls(){return area<3200?8:5;}
    public int reach(int attempt){
        return enabled() && attempt>=5 && area>=2500?VILLAGES_EXTRAROAD:0;
    }
    private int height(int x,int z){
        return ground.computeIfAbsent(((long)x<<32)^(z&0xffffffffL),k->{
            var c=index.columnOn(host,x,z);
            if(c==null || c.topY()!=c.groundY() || c.groundY()-c.bottomY()<6)return -10000;
            return c.groundY();
        });
    }
    public VillageLayout evaluate(Structure.GenerationStub stub,int attempt){
        if(!enabled())return VillageLayout.assess(stub.getPiecesBuilder());
        // Retain original proposals as controls and alternatives for difficult sites.
        sockets=accepted=0;
        preferFrontage=attempt==6 || area<3200;
        rng=RandomSource.create(IslandGeometry.coordinateHash(host.noiseSeed(),attempt,goal));
        StructurePiecesBuilder builder=attempt<5?stub.getPiecesBuilder():
                ScopedValue.where(CURRENT,this).call(stub::getPiecesBuilder);
        return VillageLayout.assess(builder);
    }
    public static String building(StructurePoolElement e){
        if(!(e instanceof SinglePoolElement t) || t.getTemplateLocation()==null)return "";
        String path=t.getTemplateLocation().getPath();
        if(!VillageDeck.house(path) || path.contains("farm") || path.contains("stable") ||
                path.contains("animal_pen") || path.contains("accessory") || path.contains("meeting_point"))return "";
        return path.substring(path.lastIndexOf('/')+1);
    }
    public void infill(Holder<StructureTemplatePool> pool,List<StructurePoolElement> choices,int depth,int maxDepth){
        // Only resolve occupants beyond the final street level. Never extend the road graph there.
        if(depth>maxDepth){
            if(!pool.unwrapKey().map(k->k.identifier().getPath().endsWith("/villagers")).orElse(false))
                choices.clear();
            return;
        }
        if(depth==maxDepth && (preferFrontage || !pool.unwrapKey().map(k->k.identifier().getPath().endsWith("/houses")).orElse(false)))return;
        if(preferFrontage && accepted<goal && sockets<VILLAGES_ATTEMPTS && pool.unwrapKey().map(k->
                k.identifier().getNamespace().equals("minecraft") && k.identifier().getPath().endsWith("/streets")).orElse(false)){
            // Prefer a segment with usable frontage over another empty intersection.
            if(!choices.isEmpty() && choices.getFirst()!=EmptyPoolElement.INSTANCE && rng.nextInt(100)<55){
                for(int i=0;i<Math.min(10,choices.size());i++){
                    var option=choices.get(i);
                    if(option==EmptyPoolElement.INSTANCE)break;
                    int lots=frontage.computeIfAbsent(option,e->(int)e.getShuffledJigsawBlocks(templates,BlockPos.ZERO,
                        net.minecraft.world.level.block.Rotation.NONE,RandomSource.create(42L)).stream()
                        .filter(j->j.pool().identifier().getPath().endsWith("/houses")).count());
                    if(lots>=3){Collections.swap(choices,i,0);break;}
                }
            }
            return;
        }
        if(sockets>=VILLAGES_ATTEMPTS || accepted>=goal || !pool.unwrapKey().map(k->
            k.identifier().getNamespace().equals("minecraft") && k.identifier().getPath().endsWith("/houses")).orElse(false))return;
        if(!choices.isEmpty() && !building(choices.getFirst()).isEmpty())return;
        if(rng.nextInt(100)>=Math.min(96,65*VILLAGES_DENSITY/100))return;
        sockets++;
        // Keep the entire fallback list. At terminal depth only the fallback was supplied.
        var candidates=new LinkedHashMap<String,StructurePoolElement>();
        for(var e:pool.value().getShuffledTemplates(rng)){
            String name=building(e);
            if(!name.isEmpty())candidates.putIfAbsent(name,e);
            if(candidates.size()>=4)break;
        }
        choices.addAll(0,candidates.values());
        if(!candidates.isEmpty())bonus++;
    }
    public boolean blocked(boolean collision,StructurePoolElement element,BoundingBox bounds){
        if(building(element).isEmpty()){
            // A short bridge may cross water; a street ending off the host cannot feed houses.
            if(!collision && preferFrontage && element instanceof SinglePoolElement t &&
                    t.getTemplateLocation()!=null && VillageDeck.street(t.getTemplateLocation().getPath())){
                int x=bounds.getCenter().getX(),z=bounds.getCenter().getZ();
                return bounds.getXSpan()>bounds.getZSpan()
                    ? height(bounds.minX(),z)<-999 || height(bounds.maxX(),z)<-999
                    : height(x,bounds.minZ())<-999 || height(x,bounds.maxZ())<-999;
            }
            return collision;
        }
        if(collision){collisions++;return true;}
        boolean ok=plots.computeIfAbsent(bounds,this::safe);
        if(ok)accepted++;else rejected++;
        return !ok;
    }
    private boolean safe(BoundingBox b){
        int low=999,high=-999;
        for(int i=0;i<3;i++)for(int j=0;j<3;j++){
            int x=b.minX()+i*(b.getXSpan()-1)/2,z=b.minZ()+j*(b.getZSpan()-1)/2;
            int y=height(x,z);
            if(y<b.minY()-4 || y>b.minY()+3)return false;
            low=Math.min(low,y);high=Math.max(high,y);
            for(var c:index.columns(x,z))if(!c.island().equals(host) && c.bottomY()<=b.maxY()+1 && c.topY()>=b.minY()-4)return false;
        }
        return high-low<=VILLAGES_SLOPE;
    }
    public int score(VillageLayout layout){
        if(!enabled())return layout.score();
        int buildings=layout.buildings(),length=layout.roadLength();
        var types=new HashSet<String>();
        int services=0;
        for(var p:layout.pieces().build().pieces())if(p instanceof PoolElementStructurePiece pool){
            String name=building(pool.getElement());
            if(!name.isEmpty())types.add(name);
            else if(pool.getElement() instanceof SinglePoolElement t && t.getTemplateLocation()!=null &&
                    VillageDeck.house(t.getTemplateLocation().getPath()))services++;
        }
        int excess=Math.max(0,length-17*buildings-6*services);
        return Math.min(goal,buildings)*120-Math.max(0,buildings-goal)*12+
                4*types.size()+5*Math.min(services,4)-Math.min(105,length/3+excess/2);
    }
    public void report(ChunkPos pos){
        if(Boolean.getBoolean("radiant_isles.villageReport"))
            System.out.println("VPLAN "+pos.x()+" "+pos.z()+" "+area+" "+goal+" "+rejected+" "+collisions+" "+bonus);
    }
}
