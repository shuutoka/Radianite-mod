package fr.lotaku.radiantisles.world;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

/** One oriented rigid piece, checked before the start is exposed to placement or locate. */
public final class SitePlanner {
    public static boolean owns(Holder<StructureTemplatePool> p){return p.unwrapKey().map(k->
        k.identifier().getNamespace().equals("radiant_isles")&&k.identifier().getPath().startsWith("sites/")).orElse(false);}
    public static Optional<Structure.GenerationStub> plan(Structure.GenerationContext c,Holder<StructureTemplatePool> pool,
                                                          HeightProvider datum,boolean buried){
        if(!(c.chunkGenerator() instanceof IslandChunkGenerator gen))return Optional.empty();
        var idx=gen.terrainIndex();var rng=c.random();var manager=c.structureTemplateManager();
        var element=pool.value().getRandomTemplate(rng);if(!(element instanceof SinglePoolElement))return Optional.empty();
        var rot=Rotation.getRandom(rng);var bounds=element.getBoundingBox(manager,BlockPos.ZERO,rot);
        int delta=datum.sample(rng,new WorldGenerationContext(gen,c.heightAccessor()));
        String family=pool.unwrapKey().orElseThrow().identifier().getPath();
        String id=((SinglePoolElement)element).getTemplateLocation().getPath();
        if(EnvironmentalSites.owns(family)){
            var crystal=family.equals("sites/rocky_talus")?pool.value().getTemplates().stream()
                .map(pair->pair.getFirst()).filter(e->e instanceof SinglePoolElement t &&
                    t.getTemplateLocation().getPath().endsWith("/rocky_talus_crystal")).findFirst().orElse(null):null;
            return EnvironmentalSites.plan(c,gen,element,rot,bounds,family,id,crystal);
        }
        boolean cherry=family.equals("sites/cherry_rest");
        boolean secret=family.equals("sites/secret");
        boolean fitted=family.equals("sites/cache")||family.equals("sites/drypond")||family.equals("sites/igloopond");
        // Template-specific surface datums, measured from the authored basin rims.
        if(id.equals("pondv2"))delta=-3;
        if(secret){
            int underground=Math.clamp(Integer.getInteger("radiant_isles.secretUnderground",50),0,100);
            int semi=Math.clamp(Integer.getInteger("radiant_isles.secretSemi",30),0,100-underground);
            int roll=rng.nextInt(100);buried=roll<underground;
            delta=buried?-4:roll<underground+semi?-bounds.getYSpan()/2:0;
        }
        int cx=c.chunkPos().getMiddleBlockX(),cz=c.chunkPos().getMiddleBlockZ();
        // Keep the anchor within the chosen candidate chunk. Never query populated chunks.
        for(int[] probe:new int[][]{{0,0},{-5,4},{5,-4},{-4,-5},{4,5}}){
            int x=cx+probe[0],z=cz+probe[1];var surface=idx.hostSurface(x,z,col->col.topY()==col.groundY() && col.island().size().ordinal()>=IslandGeometry.IslandSize.SMALL.ordinal() && c.validBiome().test(c.biomeResolver().getNoiseBiome(x>>2,col.groundY()>>2,z>>2)));
            if(surface==null||surface.island().size().ordinal()<IslandGeometry.IslandSize.SMALL.ordinal()||surface.topY()!=surface.groundY())continue;
            if(cherry && (!surface.island().biomeId().toString().equals("minecraft:cherry_grove")
                    || !c.biomeResolver().getNoiseBiome(x>>2,surface.groundY()>>2,z>>2)
                        .is(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE)))continue;
            var host=surface.island();int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
            var shift=new BlockPos(x-bounds.getCenter().getX(),0,z-bounds.getCenter().getZ());
            var box=bounds.moved(shift.getX(),0,shift.getZ());boolean ok=true;
            int y;
            if(fitted){
                y=GroundFit.fit(gen,host,shift,rot,id);
                if(y==Integer.MIN_VALUE || y+box.getYSpan()>c.heightAccessor().getMaxY())continue;
            }else{
            var columns=new ArrayList<IslandGeometry.IslandColumn>();
            scan:for(int bx=box.minX()-1;bx<=box.maxX()+1;bx++)for(int bz=box.minZ()-1;bz<=box.maxZ()+1;bz++){
                var col=idx.columnOn(host,bx,bz);if(col==null||col.topY()!=col.groundY()){ok=false;break scan;}
                min=Math.min(min,col.groundY());max=Math.max(max,col.groundY());columns.add(col);
            }
            if(!ok||max-min>(buried?12:cherry?1:delta==0?2:3))continue;
            y=min+delta-(buried?box.getYSpan():0);
            if(y+box.getYSpan()>c.heightAccessor().getMaxY())continue;
            if(y<c.heightAccessor().getMinY()+2)continue;
            if(columns.stream().anyMatch(col->col.bottomY()>y-3))continue;
            if(cherry&&!c.biomeResolver().getNoiseBiome(x>>2,y>>2,z>>2)
                    .is(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE))continue;
            // Cave-aware support, including the perimeter below ponds. Sample actual base columns
            // only after the cheap island/biome/slope checks succeeded.
            scan:for(int bx=box.minX()-1;bx<=box.maxX()+1;bx++)for(int bz=box.minZ()-1;bz<=box.maxZ()+1;bz++){
                var col=gen.siteColumn(idx.columnOn(host,bx,bz),bx,bz);
                int hi=buried?y+box.getYSpan()+1:y-1;
                if(cherry){
                    for(int yy=max+1;yy<=y+box.getYSpan();yy++)
                        if(!col.apply(yy).isAir()){ok=false;break scan;}
                }
                for(int yy=y-2;yy<=hi;yy++)if(!col.apply(yy).isSolid()){ok=false;break scan;}
            }
            if(!ok)continue;
            }
            var origin=new BlockPos(shift.getX(),y,shift.getZ());var actual=element.getBoundingBox(manager,origin,rot);
            var piece=new PoolElementStructurePiece(manager,element,origin,element.getGroundLevelDelta(),rot,actual,LiquidSettings.IGNORE_WATERLOGGING);
            var entrance=secret?SecretAccess.plan(c,gen,host,origin,rot):null;
            if(secret && entrance==null)continue;
            var stub=new Structure.GenerationStub(new BlockPos(x,surface.groundY(),z),b->{
                b.addPiece(piece);
                if(entrance!=null)b.addPiece(entrance);
            });
            if(c.isValidBiome(stub)){
                var volume=entrance==null?actual:BoundingBox.encapsulating(actual,entrance.getBoundingBox());
                return gen.conflicts(c,volume,family,host)?Optional.empty():Optional.of(stub);
            }
        }
        return Optional.empty();
    }
    private SitePlanner(){}
}
