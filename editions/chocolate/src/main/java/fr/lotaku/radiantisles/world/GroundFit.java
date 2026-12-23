package fr.lotaku.radiantisles.world;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;

/** Sparse bottom contacts from the authored templates: local X, Z and lowest solid Y. */
public final class GroundFit {
    private static final Map<String,String> CONTACTS=Map.ofEntries(
        Map.entry("cache","BCABDABEACAACBACCACDACEACFACGACHADAADBADCADDADEADFADGADHAEAAEBAECAEDAEEAEFAEGAEHAFAAFBAFCAFDAFEAFFAFGAFHA"),
        Map.entry("cache_cyan","BDBBEBCCBCDBCEBCFBDCBDDBDEADFBEABEBBECBEDBEEBEFBEGBEHBFDBFEB"),
        Map.entry("cache_green","BDBBEBCCBCDBCEBCFBDCBDDCDEADFBEABEBBECBEDBEEBEFBEGBEHBFDBFEB"),
        Map.entry("cache_red","BDBBEBCCBCDBCEBCFBDABDCBDDBDEADFBEABEBBECBEDBEEBEFBEGBEHBFDBFEB"),
        Map.entry("drypond","AEDAFDAGDAHEBCDBDDBEDBFDBGBBHBBIDCBDCCDCDCCECCFCCGCCHCCIDDBDDCCDDCDECDFBDGCDHBDICEADEBDECCEDCEEAEFAEGCEHBEIDFADFBDFCAFDAFEBFFCFGCFHBFICGADGBCGCCGDCGECGFCGGCGHBGIDHAEHBDHCCHDCHECHFCHGDHHCHICIECIFDIGDIHCIIC"),
        Map.entry("drypond_small","ABBACCADBAEBAFBBBBBCBBDABEABFBCABCBBCCACDACEACFBCGBDACDBBDCBDDADEBDFBEBBECBEDBEEBEFB"),
        Map.entry("drypondv2","AEDAFDAGDAHCBCDBDDBEDBFDBGBBHBBIDCBDCCDCDBCECCFCCGCCHCCIDDBDDCCDDCDECDFBDGBDHBDICEADEBCECCEDCEEBEFAEGCEHBEIDFADFBDFCAFDAFEBFFBFGBFHBFICGADGBCGCCGDCGEBGFBGGCGHBGIDHAEHBDHCCHDCHECHFCHGCHHCHICIBDICCIDDIECIFBIGBIHBIICJDDJECJFBJGC"),
        Map.entry("drypondv3","AEDAFDAGEAHCBCDBDDBEBBFDBGBBHBBIDCAECBDCCDCDBCEBCFBCGBCHCCIDDAEDBDDCCDDBDEBDFBDGBDHBDICEADEBCECBEDBEEBEFAEGCEHBEIDFADFBDFCBFDBFEBFFBFGBFHBFICGADGBCGCCGDBGEBGFBGGBGHBGIDHAEHBDHCCHDBHECHFBHGBHHCHICIBDICCIDDIECIFCIGBIHBIICJBFJDDJECJFCJGCJHD"),
        Map.entry("igloopond","ACIADIAEIAFIAGIBBIBCHBDHBEHBFHBGIBHICAICBHCCHCDHCEGCFHCGHCHIDAIDBHDCHDDGDEGDFGDGHDHIEAIEBHECHEDGEEHEFHEGHEHIEIIFAIFBIFCHFDHFEHFFIFGHFHIFIIFJIFKIGCIGDIGEHGFIGGHGHIGIIGJIGKIGLIGMIHDIHEIHFIHGIHHIHIIHJIHKIHLIHMJIDAIEAIFAIGAIHAIIAIJAIKAILAIMJINJJDAJEAJFAJGAJHAJIAJJAJKAJLAJMAJNAJOJKDAKEAKFAKGAKHAKIAKJAKKAKLAKMAKNAKOJLDALEALFALGALHALIALJALKALLALMALNALOJMDAMEAMFAMGAMHAMIAMJAMKAMLAMMJMNJNKJNLJNMJ"),
        Map.entry("treerock","ACAAEAAJABDABEKBFKBGABIABJABKACAACCACDACEACFGCGKCHACIACJIDBADCADDADEADFCDGGDHHDIHDJADKIEBAECAEDFEEFEFAEGGEHAEIHEJAEKAFAJFBJFCGFDCFEFFFGFGGFHGFIHFJIFKAGAJGBAGCIGDAGEGGFGGGGGHHGIHGJIHAAHBJHCIHDJHEAHFHHGHHHAHIAIBJICJIDAIFAIHA"));
    // Lowest snow block at local Y 6..9 with no authored cell between it and
    // the cellar roof. This is separate from the bottom contacts of the cellar.
    private static final String SNOW_FLOOR="ACIADIAGIBBIBCHBDHBEHBFHBGIBHICAICCHCDHCEGCFHCGHDAIDBHDCHDDGDEGDFGDGHEAIEBHECHEEHEFHEGHEHIEIIFAIFBIFDHFEHFGHFHIFIIFJIFKIGDIGEHGGHGHIGIIGJIGKIGLIGMIHDIHEIHFIHGIHHIHIIHJIHKIHLIHMJIEIIFIIGIIHIIIIIJIIKIILIIMJINJJEIJFIJGIJHIJIIJJIJKIJLIJNJJOJKEIKFIKGIKHIKIIKJIKKIKOJLEILFILGILHILIILJILKILLILNJLOJMEIMFIMGIMHIMJJMKJMLJMMJMNJNKJNLJNMJ";
    private static boolean snowFit(IslandChunkGenerator gen,IslandGeometry.Island host,BlockPos start,Rotation rotation){
        int total=0;
        for(int i=0;i<SNOW_FLOOR.length();i+=3){
            var p=point(SNOW_FLOOR,i,rotation,start);
            var col=gen.terrainIndex().columnOn(host,p.getX(),p.getZ());
            if(col==null || col.topY()!=col.groundY())return false;
            int gap=Math.max(0,p.getY()-1-col.groundY());
            if(gap>BuildTuning.VILLAGES_SNOWDEPTH)return false;
            total+=gap;
            if(gap>0 && !gen.siteColumn(col,p.getX(),p.getZ()).apply(col.groundY()).isSolid())return false;
        }
        return total<=SNOW_FLOOR.length()/3;
    }
    private static void snowBase(WorldGenLevel level,PoolElementStructurePiece piece,BoundingBox clip){
        for(int i=0;i<SNOW_FLOOR.length();i+=3){
            var p=point(SNOW_FLOOR,i,piece.getRotation(),piece.getPosition());
            if(!clip.isInside(p) || !level.getBlockState(p).is(Blocks.SNOW_BLOCK))continue;
            int n=0;
            while(n<BuildTuning.VILLAGES_SNOWDEPTH){
                var state=level.getBlockState(p.below(n+1));
                if(!(state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.SHORT_GRASS)))break;
                n++;
            }
            var bottom=p.below(n+1);
            if(!level.getBlockState(bottom).isSolidRender() || level.getBlockEntity(bottom)!=null)continue;
            for(int j=n;j>0;j--)level.setBlock(p.below(j),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        }
    }
    private static BlockPos point(String mask,int i,Rotation r,BlockPos start){
        return new BlockPos(mask.charAt(i)-65,mask.charAt(i+2)-65,mask.charAt(i+1)-65).rotate(r).offset(start);
    }
    static int fit(IslandChunkGenerator gen,IslandGeometry.Island host,BlockPos shift,Rotation r,String id){
        var idx=gen.terrainIndex();
        var mask=CONTACTS.get(id);
        boolean ice=id.equals("igloopond"),cache=id.startsWith("cache");
        int datum=ice?8:cache?0:id.endsWith("_small")?2:4;
        int[] heights=new int[mask.length()/3];int count=0;
        for(int i=0;i<mask.length();i+=3){
            var p=point(mask,i,r,shift);
            if(p.getY()>datum+1)continue;
            var col=idx.columnOn(host,p.getX(),p.getZ());
            if(col==null || col.topY()!=col.groundY())return Integer.MIN_VALUE;
            heights[count++]=col.groundY();
        }
        Arrays.sort(heights,0,count);
        if(count==0 || heights[count-1]-heights[0]>(ice?5:3))return Integer.MIN_VALUE;
        // Anchor at the upper bank; only the authored pit stays below the surface.
        int ground=heights[Math.min(count-1,count*4/5)];
        if(heights[count-1]>ground+1)return Integer.MIN_VALUE;
        int origin=ground-datum;
        for(int i=0;i<mask.length();i+=3){
            var p=point(mask,i,r,shift);
            int x=p.getX(),z=p.getZ();
            var col=idx.columnOn(host,x,z);
            if(col==null || col.topY()!=col.groundY())return Integer.MIN_VALUE;
            int base=origin+Math.min(p.getY(),datum);
            if(col.bottomY()>base-2 || col.groundY()<base-(ice?3:2))return Integer.MIN_VALUE;
            int support=Math.min(base-1,col.groundY());
            var rock=gen.siteColumn(col,x,z);
            if(!rock.apply(support).isSolid() || !rock.apply(support-1).isSolid())return Integer.MIN_VALUE;
            for(var up:idx.columns(x,z))if(up.topY()>col.topY() && up.bottomY()<=ground+(ice?7:5))return Integer.MIN_VALUE;
        }
        if(ice && !snowFit(gen,host,shift.atY(origin),r))return Integer.MIN_VALUE;
        return origin;
    }

    // Only bridge shallow gaps under occupied cells. Never clear a bounding rectangle.
    public static void blend(WorldGenLevel level,PoolElementStructurePiece piece,BoundingBox clip,String name){
        var mask=CONTACTS.get(name);
        if(mask==null)return;
        if(name.equals("igloopond"))return; // handled after template placement
        boolean tree=name.equals("treerock"),ice=name.equals("igloopond");
        int datum=tree||name.startsWith("cache")?0:ice?8:name.endsWith("_small")?2:4;
        for(int i=0;i<mask.length();i+=3){
            if(mask.charAt(i+2)-65>datum+(tree?0:1))continue;
            var p=point(mask,i,piece.getRotation(),piece.getPosition()).below();
            if(!clip.isInside(p))continue;
            var fill=ice?Blocks.SNOW_BLOCK:tree?Blocks.GRASS_BLOCK:Blocks.DIRT;
            int gap=0;
            while(gap<=(tree?1:ice?4:3) && level.isEmptyBlock(p.below(gap)))gap++;
            if(gap>(tree?1:ice?4:3)||!level.getBlockState(p.below(gap)).isSolid())continue;
            for(int j=gap-1;j>=0;j--)level.setBlock(p.below(j),fill.defaultBlockState(),2);
        }
    }

    // SnowAndFreezeFeature can replace authored multi-layer snow with one layer.
    static void restoreSnow(WorldGenLevel level,net.minecraft.world.level.StructureManager manager,
                            net.minecraft.world.level.ChunkPos chunk){
        var id=net.minecraft.resources.Identifier.fromNamespaceAndPath("radiant_isles","igloopond");
        for(var start:manager.startsForStructure(chunk.x(),chunk.z(),s->
                s instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure j
                && j.getStartPool().unwrapKey().map(k->k.identifier().toString().equals("radiant_isles:sites/igloopond")).orElse(false))){
            for(var part:start.getPieces()){
                if(!(part instanceof PoolElementStructurePiece piece)
                        || !(piece.getElement() instanceof net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement element)
                        || !id.equals(element.getTemplateLocation()))continue;
                snowBase(level,piece,new BoundingBox(chunk.getMinBlockX(),level.getMinY(),chunk.getMinBlockZ(),
                        chunk.getMaxBlockX(),level.getMaxY(),chunk.getMaxBlockZ()));
                var templates=((fr.lotaku.radiantisles.mixin.VillagePieceAccess)(Object)piece).radiant$templateManager();
                var settings=new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                        .setRotation(piece.getRotation());
                templates.get(id).ifPresent(template->{
                    for(var b:template.filterBlocks(piece.getPosition(),settings,Blocks.SNOW)){
                        var p=b.pos();
                        if((p.getX()>>4)!=chunk.x() || (p.getZ()>>4)!=chunk.z())continue;
                        var old=level.getBlockState(p);
                        if(old!=b.state() && (old.isAir() || old.is(Blocks.SNOW)) && b.state().canSurvive(level,p))
                            level.setBlock(p,b.state(),2);
                    }
                });
            }
        }
    }

    public static void blendTalus(IslandChunkGenerator gen,WorldGenLevel level,PoolElementStructurePiece piece,
                                  BoundingBox clip,net.minecraft.resources.Identifier id){
        var templates=((fr.lotaku.radiantisles.mixin.VillagePieceAccess)(Object)piece).radiant$templateManager();
        var template=templates.get(id).orElse(null);
        if(template==null)return;
        var settings=new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                .setRotation(piece.getRotation());
        var idx=gen.terrainIndex();
        for(var slab:List.of(Blocks.COBBLESTONE_SLAB,Blocks.MOSSY_COBBLESTONE_SLAB,Blocks.STONE_SLAB)){
            for(var info:template.filterBlocks(piece.getPosition(),settings,slab)){
                var pos=info.pos();
                if(!clip.isInside(pos))continue;
                var state=level.getBlockState(pos);
                if(!state.is(slab) || state.getValue(SlabBlock.TYPE)!=net.minecraft.world.level.block.state.properties.SlabType.BOTTOM
                        || !state.getFluidState().isEmpty() || !level.isEmptyBlock(pos.above())
                        || !level.getBlockState(pos.below()).isSolidRender())continue;
                for(var col:idx.columns(pos.getX(),pos.getZ())){
                    if(col.groundY()!=pos.getY())continue;
                    for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
                        var q=pos.relative(dir);
                        var bank=idx.columnOn(col.island(),q.getX(),q.getZ());
                        if(bank!=null && bank.groundY()==pos.getY() && bank.groundY()==bank.topY()){
                            level.setBlock(pos,Blocks.GRAVEL.defaultBlockState(),2);break;
                        }
                    }
                }
            }
        }
    }
}
