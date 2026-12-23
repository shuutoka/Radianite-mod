package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.BuildTuning.*;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.Structure;
import java.util.List;

/** Shared immutable density fields. All Y values are inclusive block coordinates. */
public final class LowerWorld {
    final long seed;
    private final PerlinNoise room,tube,warp,rock;
    static final int LOW=WORLD_MINY;
    static final int ROOF_MAX=LOWER_ROOF+LOWER_VARIATION;
    static final int CLOUD_LOW=SNOW_TOP-SNOW_UPPERAMPLITUDE-SNOW_THICKNESS+1;
    static final Identifier BIOME=Identifier.withDefaultNamespace("deep_dark");
    LowerWorld(long seed){
        this.seed=seed;
        room=new PerlinNoise(RandomSource.create(seed^0x569cabL));
        tube=new PerlinNoise(RandomSource.create(seed^0x9521acL));
        warp=new PerlinNoise(RandomSource.create(seed^0x925ea1L));
        rock=new PerlinNoise(RandomSource.create(seed^0x471beaL));
    }
    static boolean city(Structure s){
        return s instanceof JigsawStructure j && j.getStartPool().unwrapKey().map(k->
            k.identifier().toString().equals("minecraft:ancient_city/city_center")).orElse(false);
    }
    private int variation(int x,int z,long salt,int scale,int amplitude){
        return (int)Math.round(valueNoise(seed^salt,x,z,scale)*amplitude);
    }
    int top(int x,int z){
        int grain=(int)Long.remainderUnsigned(coordinateHash(seed^0x2701,x,z),5)-2;
        return SNOW_TOP+Math.clamp(variation(x,z,0x9101,SNOW_UPPERSCALE,SNOW_UPPERAMPLITUDE)
            + Integer.signum(grain/2),-SNOW_UPPERAMPLITUDE,SNOW_UPPERAMPLITUDE);
    }
    int bottom(int x,int z,int top){
        double jitter=unitDouble(coordinateHash(seed^0x8303,x,z))*3-1.5;
        double depth=(SNOW_MINIMUM+SNOW_THICKNESS)*.5
            +valueNoise(seed^0x5391,x,z,SNOW_LOWERSCALE)*SNOW_LOWERAMPLITUDE+jitter;
        return top+1-Math.clamp((int)Math.round(depth),SNOW_MINIMUM,SNOW_THICKNESS);
    }
    int roof(int x,int z){
        double relief=.70*valueNoise(seed^0x500d,x,z,LOWER_SCALE)
            +.85*warp.get(x/19.,z/19.)+.34*rock.get(x/8.,z/8.);
        return LOWER_ROOF+(int)Math.round(LOWER_VARIATION*Math.clamp(relief,-1.,1.));
    }
    static boolean undergroundBiome(int y){return LOWER_ENABLED && y<=ROOF_MAX+3;}
    final class Column {
        final int x,z,roof,top,bottom;
        final double offset,wet;
        final long hash;
        int cityFloor=Integer.MIN_VALUE;
        double cityRadius;
        Column(int x,int z,List<StructureStart> starts){
            this.x=x;this.z=z;roof=roof(x,z);top=top(x,z);bottom=bottom(x,z,top);
            hash=coordinateHash(seed,x,z);
            offset=warp.get(x/46.,z/46.)*6;
            wet=valueNoise(seed^0x442f,x,z,46);
            for(var start:starts){
                var b=start.getPieces().getFirst().getBoundingBox();
                var c=b.getCenter();
                double r=Math.hypot(x-c.getX(),z-c.getZ());
                if(b.maxY()<-64 && r<114+offset){
                    cityFloor=b.minY();cityRadius=r;
                    break;
                }
            }
        }
        BlockState at(int y){
            if(SNOW_ENABLED && y>=bottom && y<=top)return Blocks.POWDER_SNOW.defaultBlockState();
            if(!LOWER_ENABLED || y>roof || y<LOW)return Blocks.AIR.defaultBlockState();
            int h=y-LOW;
            if(h==0||h<4 && ((hash>>>(h*3))&3)>=h)return Blocks.BEDROCK.defaultBlockState();
            boolean hollow=false;
            if(cityFloor!=Integer.MIN_VALUE && y<roof-3 && y>cityFloor-4){
                hollow=y>=cityFloor+2 && y<=cityFloor+12+(1-cityRadius/120)*15+offset;
            }else if(LOWER_CAVES && h>4 && (cityFloor==Integer.MIN_VALUE || y<roof-3)){
                double a=room.get(x/34.,(y+offset)/15.,z/34.);
                hollow=a>.30;
                if(!hollow){
                    double b=tube.get(x/24.,y/17.,z/24.);
                    // Outside these bounds neither original cave predicate can pass.
                    if(b*b<.024 || (a>0 && Math.abs(b)<.26)){
                        double c=warp.get(x/28.,y/21.,z/28.);
                        hollow=b*b+c*c<.024 || (a>0 && Math.abs(c)<.07 && Math.abs(b)<.26);
                    }
                }
            }
            if(hollow){
                if(cityFloor==Integer.MIN_VALUE && h<=12)return (wet>.18?Blocks.WATER:Blocks.LAVA).defaultBlockState();
                return Blocks.CAVE_AIR.defaultBlockState();
            }
            double layer=rock.get(x/16.,y/10.,z/16.);
            if(layer>.54)return Blocks.TUFF.defaultBlockState();
            if(layer<-.55)return Blocks.ANDESITE.defaultBlockState();
            if(layer>.42 && h>35)return Blocks.GRANITE.defaultBlockState();
            return Blocks.DEEPSLATE.defaultBlockState();
        }
    }
    private record Vein(String id,int count,int min,int max){}
    private static final List<Vein> VEINS=List.of(new Vein("coal",LOWER_VEINS_COAL,55,96),new Vein("iron",LOWER_VEINS_IRON,15,85),
        new Vein("copper_small",LOWER_VEINS_COPPER,40,90),new Vein("gold",LOWER_VEINS_GOLD,12,65),new Vein("redstone",LOWER_VEINS_REDSTONE,8,52),
        new Vein("diamond_small",LOWER_VEINS_DIAMOND*LOWER_DIAMONDMULTIPLIER,9,38),new Vein("lapis",LOWER_VEINS_LAPIS,16,67),
        new Vein("emerald",LOWER_VEINS_EMERALD*LOWER_EMERALDMULTIPLIER,22,68));
    // Use vanilla configured features with local vertical bands, not the Overworld's absolute Y.
    void decorate(WorldGenLevel level, IslandChunkGenerator gen,int x,int z){
        var features=level.registryAccess().lookupOrThrow(Registries.FEATURE);
        var random=RandomSource.create(coordinateHash(seed^0x554073L,x,z));
        // Keep sculk and each ore on independent deterministic streams.
        if(LOWER_ORES)for(var v:VEINS){
            var feature=features.getValue(Identifier.fromNamespaceAndPath("radiant_isles","lower/ore_"+v.id));
            var vein=RandomSource.create(coordinateHash(seed^0x7d1193L^v.id.hashCode(),x,z));
            for(int i=0;i<v.count;i++){
                int u=x+vein.nextInt(16), w=z+vein.nextInt(16);
                int depth=roof(u,w)-LOW-4;
                int y=LOW+4+depth*vein.nextIntBetweenInclusive(v.min,v.max)/100;
                feature.place(level,gen,vein,new BlockPos(u,y,w));
            }
        }
        if(!LOWER_CAVES)return;
        var patch=features.getValue(Identifier.withDefaultNamespace("sculk_patch_deep_dark"));
        for(int i=0;i<5;i++){
            int u=x+random.nextInt(16),w=z+random.nextInt(16);
            for(int y=roof(u,w)-5;y>LOW+9;y--){
                var p=new BlockPos(u,y,w);
                if(!level.isEmptyBlock(p)||!level.isEmptyBlock(p.above()))continue;
                var floor=level.getBlockState(p.below());
                if(!floor.is(Blocks.DEEPSLATE)&&!floor.is(Blocks.TUFF))continue;
                patch.place(level,gen,random,p);
                if(level.isEmptyBlock(p)&&level.getBlockState(p.below()).is(Blocks.SCULK)){
                    int n=random.nextInt(12);
                    if(n==0)level.setBlock(p,Blocks.SCULK_SHRIEKER.defaultBlockState().setValue(
                        net.minecraft.world.level.block.SculkShriekerBlock.CAN_SUMMON,true),2);
                    else if(n<4)level.setBlock(p,Blocks.SCULK_SENSOR.defaultBlockState(),2);
                }
                break;
            }
        }
    }

    // Reconstruct nearby cluster centers, writing only the current chunk.
    void spikes(WorldGenLevel level,ChunkPos chunk,StructureManager manager){
        int x0=chunk.getMinBlockX(),z0=chunk.getMinBlockZ();
        int cap=SNOW_ENABLED?CLOUD_LOW-LOWER_SEPARATION-1:ROOF_MAX+5;
        var pos=new BlockPos.MutableBlockPos();
        for(int i=chunk.x()-1;i<=chunk.x()+1;i++)for(int j=chunk.z()-1;j<=chunk.z()+1;j++){
            long key=coordinateHash(seed^0x75edb114L,i,j);
            if(unitDouble(key)*100>=LOWER_DRIPSTONEPERCENT)continue;
            int cx=i*16+(int)(key&15),cz=j*16+(int)((key>>>4)&15);
            int radius=3+(int)((key>>>8)&1);
            if(cx+radius<x0 || cx-radius>x0+15 || cz+radius<z0 || cz-radius>z0+15)continue;
            if(LOWER_CITIES && !manager.startsForStructure(chunk.x(),chunk.z(),LowerWorld::city).isEmpty())return;
            for(int x=Math.max(x0,cx-radius);x<=Math.min(x0+15,cx+radius);x++)
                for(int z=Math.max(z0,cz-radius);z<=Math.min(z0+15,cz+radius);z++){
                    double r=((x-cx)*(x-cx)+(z-cz)*(z-cz))/(double)(radius*radius);
                    if(r>1 || unitDouble(coordinateHash(key,x,z))>.60-.51*r)continue;
                    int y=ROOF_MAX;
                    while(y>LOW+12 && level.isEmptyBlock(pos.set(x,y,z)))y--;
                    if(y<=LOW+12)continue;
                    var base=level.getBlockState(pos);
                    if(!base.is(Blocks.DEEPSLATE)&&!base.is(Blocks.TUFF)&&!base.is(Blocks.ANDESITE)&&!base.is(Blocks.GRANITE))continue;
                    int height=Math.min(cap-y,1+(int)((5-3*r)*unitDouble(coordinateHash(key^0x7db0L,x,z))));
                    int h=0;
                    while(h<height && level.isEmptyBlock(pos.set(x,y+h+1,z)))h++;
                    for(int k=1;k<=h;k++){
                        var thickness=k==h?SpeleothemThickness.TIP:k==h-1?SpeleothemThickness.FRUSTUM:
                            k==1?SpeleothemThickness.BASE:SpeleothemThickness.MIDDLE;
                        var state=Blocks.POINTED_DRIPSTONE.defaultBlockState()
                            .setValue(PointedDripstoneBlock.TIP_DIRECTION,Direction.UP)
                            .setValue(PointedDripstoneBlock.THICKNESS,thickness);
                        level.setBlock(pos.set(x,y+k,z),state,2);
                    }
                }
        }
    }
}
