package fr.lotaku.radiantisles.world;

import java.io.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

/** Geometry is planned without loading adjacent chunks. Only the current chunk is written. */
public final class VillageDeck {
    private VillageDeck() {}
    record Timber(Block deck,Block post,Block stairs,Block slab){}
    static final Timber OAK=new Timber(Blocks.OAK_PLANKS,Blocks.OAK_FENCE,Blocks.OAK_STAIRS,Blocks.OAK_SLAB),
        SPRUCE=new Timber(Blocks.SPRUCE_PLANKS,Blocks.SPRUCE_FENCE,Blocks.SPRUCE_STAIRS,Blocks.SPRUCE_SLAB),
        JUNGLE=new Timber(Blocks.JUNGLE_PLANKS,Blocks.JUNGLE_FENCE,Blocks.JUNGLE_STAIRS,Blocks.JUNGLE_SLAB),
        ACACIA=new Timber(Blocks.ACACIA_PLANKS,Blocks.ACACIA_FENCE,Blocks.ACACIA_STAIRS,Blocks.ACACIA_SLAB);
    record Cell(BlockPos local,String facing){}
    record Mask(List<Cell> base,List<Cell> doors,List<Cell> clear){
        Mask(List<Cell> base,List<Cell> doors){this(base,doors,List.of());}
    }
    record Plan(boolean valid,Map<BlockPos,BlockState> planks){
        boolean supportsFloor(){
            return planks.values().stream().anyMatch(s->s.is(net.minecraft.tags.BlockTags.PLANKS) || s.getBlock() instanceof SlabBlock);
        }
    }
    static final Plan EMPTY=new Plan(true,Map.of()), BAD=new Plan(false,Map.of());
    static final Map<String,Mask> MASKS=load();
    static List<Cell> parse(String row){
        if(row.isEmpty())return List.of();
        return Arrays.stream(row.split(",")).map(s->{var n=s.split(":");return new Cell(new BlockPos(
            Integer.parseInt(n[0]),Integer.parseInt(n[1]),Integer.parseInt(n[2])),n.length>3?n[3]:"");}).toList();
    }
    static Map<String,Mask> load(){
        var masks=new HashMap<String,Mask>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(VillageDeck.class.getResourceAsStream("/village-footprints.txt")),java.nio.charset.StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){var parts=line.split(" ",-1);masks.put(parts[0],new Mask(parse(parts[1]),parse(parts[2])));}
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Map.copyOf(masks);
    }
    private static final com.google.common.cache.Cache<net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate, Mask> ACTIVE =
        com.google.common.cache.CacheBuilder.newBuilder().weakKeys().maximumSize(512).build();

    private static Mask extract(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template,
                                boolean street, String id) {
        var nbt=template.save(new net.minecraft.nbt.CompoundTag());
        var palette=nbt.getListOrEmpty("palette");
        if(palette.isEmpty())return MASKS.getOrDefault(id,new Mask(List.of(),List.of()));
        var air=new ArrayList<Cell>();var low=new LinkedHashMap<Long,Cell>();var doors=new ArrayList<Cell>();
        for(var item:nbt.getListOrEmpty("blocks")){
            var atom=(net.minecraft.nbt.CompoundTag)item;var coords=atom.getListOrEmpty("pos");
            var p=new BlockPos(coords.getIntOr(0,0),coords.getIntOr(1,0),coords.getIntOr(2,0));

            var state=palette.getCompoundOrEmpty(atom.getIntOr("state",-1));
            String block=state.getStringOr("id","");
            if(!street && block.equals("minecraft:air") && p.getY()<=5)air.add(new Cell(p,""));
            var props=state.getCompoundOrEmpty("properties");
            if(block.endsWith("_door") && props.getStringOr("half","lower").equals("lower"))
                doors.add(new Cell(p,props.getStringOr("facing","north")));
            if(p.getY()>2)continue;
            if(street && !(block.contains("path")||block.endsWith(":grass_block")||block.endsWith(":gravel")
                ||block.endsWith(":cobblestone")||block.endsWith(":sandstone")||block.endsWith("_planks")))continue;
            if(block.isEmpty() || block.matches(".*(air|structure_void|jigsaw|water|lava)$") ||
               block.matches(".*(torch|door|fence|flower|sapling|short_grass|tall_grass|carpet|slab|pressure|stairs|leaves|bush|pane|button|sign).*"))continue;
            low.merge(key(p),new Cell(p,""),(a,b)->a.local.getY()<b.local.getY()?a:b);
        }
        // Floor entries come from the base layer and the layer just above it. A single
        // door without a recognized floor never authorizes a platform.
        air.removeIf(cell->{
            var floor=low.get(key(cell.local));
            if(floor==null)return true;
            int rise=cell.local.getY()-floor.local.getY();
            return rise<1 || rise>3;
        });
        return new Mask(List.copyOf(low.values()),List.copyOf(doors),List.copyOf(air));
    }
    static boolean street(String path){return path.contains("/streets/")||path.contains("/street/")||path.contains("/roads/");}
    static boolean square(String path){return path.contains("/town_centers/")||path.contains("/meeting_points/");}
    static boolean house(String path){return path.contains("/houses/")||path.contains("/house/");}

    static BlockPos world(PoolElementStructurePiece p,Cell cell){return cell.local.rotate(p.getRotation()).offset(p.getPosition());}
    static Plan plan(IslandField.Index field,PoolElementStructurePiece piece){
        if(!(piece.getElement() instanceof SinglePoolElement e)||e.getTemplateLocation()==null)return EMPTY;
        String id=e.getTemplateLocation().getPath();
        if(!id.contains("village/") || !(house(id)||street(id)||square(id)))return EMPTY;
        boolean street=street(id);
        var manager=((fr.lotaku.radiantisles.mixin.VillagePieceAccess)piece).radiant$templateManager();
        var template=manager.get(e.getTemplateLocation()).orElse(null);
        if(template==null)return EMPTY;
        var mask=IslandField.memo(ACTIVE,template,()->extract(template,street,id));
        if(mask.base.isEmpty())return EMPTY;
        var wood=id.contains("/desert/")?JUNGLE:id.contains("/savanna/")?ACACIA:id.contains("/taiga/")||id.contains("/snowy/")?SPRUCE:OAK;
        var center=piece.getBoundingBox().getCenter();int ref=piece.getPosition().getY();
        var host=field.columns(center.getX(),center.getZ()).stream().min(Comparator.comparingInt(c->Math.abs(c.groundY()-ref))).orElse(null);
        if(host==null||Math.abs(host.groundY()-ref)>16)return BAD;
        var wet=new HashSet<Long>();var cells=new HashMap<Long,BlockPos>();var ground=new HashMap<Long,Integer>();var out=new LinkedHashMap<BlockPos,BlockState>();
        for(var f:mask.base){var p=world(piece,f);long k=key(p);cells.put(k,p);var c=field.columnOn(host.island(),p.getX(),p.getZ());
            if(c!=null){ground.put(k,c.groundY());if(c.topY()>c.groundY())wet.add(k);}}
        if(street)return road(cells,ground,wet,wood,piece.getBoundingBox());
        // A broad cut or a long suspended wing is a poor layout, not a foundation job.
        int harsh=0,unsupported=0;
        for(var contact:cells.entrySet()){
            int delta=ground.getOrDefault(contact.getKey(),-10000)-contact.getValue().getY();
            if(delta>4)return BAD;
            if(delta>2 || delta< -4)harsh++;
            if(delta< -6)unsupported++;
        }
        if(harsh*3>cells.size() || unsupported*6>cells.size())return BAD;
        var anchors=new HashSet<Long>();var distance=new HashMap<Long,Integer>();var queue=new ArrayDeque<Long>();
        for(var en:cells.entrySet()){
            int g=ground.getOrDefault(en.getKey(),-10000);int y=en.getValue().getY();
            if(g>=y-1){anchors.add(en.getKey());distance.put(en.getKey(),0);queue.add(en.getKey());}
        }
        // Hits on this exact rotated floor propagate only over neighbouring floor cells.
        while(!queue.isEmpty()){long k=queue.remove();int d=distance.get(k);if(d>=6)continue;
            for(var side:Direction.Plane.HORIZONTAL){long j=key(cells.get(k).relative(side));if(cells.containsKey(j)&&distance.putIfAbsent(j,d+1)==null)queue.add(j);}}
        if(anchors.isEmpty())return BAD;
        for(var en:cells.entrySet()){
            var p=en.getValue();int g=ground.getOrDefault(en.getKey(),-10000),y=p.getY();
            if(g>=y-1)continue;
            p=p.below();
            int depth=p.getY()-g;
            if(depth>BuildTuning.STRUCTURES_SUPPORTDEPTH && !distance.containsKey(en.getKey()))return BAD;
            boolean edge=false;
            for(var side:Direction.Plane.HORIZONTAL)if(!cells.containsKey(key(p.relative(side))))edge=true;
            out.put(p,wood.deck.defaultBlockState());
            // Fence piles are separate from bridge rails. A short gap needs no stone fill.
            if(depth<=Math.min(6,BuildTuning.STRUCTURES_SUPPORTDEPTH) &&
                    (edge && Math.floorMod(p.getX()+p.getZ(),3)==0 ||
                     Math.floorMod(p.getX(),4)==0 && Math.floorMod(p.getZ(),4)==0))
                for(int yy=g+1;yy<p.getY();yy++)out.put(p.atY(yy),wood.post.defaultBlockState());
        }
        if(!BuildTuning.STRUCTURES_FOUNDATIONS && !out.isEmpty())return BAD;
        for(var c:mask.clear)out.putIfAbsent(world(piece,c),Blocks.AIR.defaultBlockState());
        for(var door:mask.doors){
            var p=world(piece,door);
            var dir=piece.getRotation().rotate(Direction.valueOf(door.facing.toUpperCase(Locale.ROOT)));
            // The door block starts at walking height. Never move a jigsaw piece.
            int walk=p.getY();
            for(int i=1;i<=3;i++){
                var q=p.relative(dir,i);
                var c=field.columnOn(host.island(),q.getX(),q.getZ());
                if(c==null || c.topY()>c.groundY()+1 || Math.abs(c.groundY()+1-walk)>4)return BAD;
                if(!piece.getBoundingBox().isInside(q))break;
                if(cells.containsKey(key(q)))continue;
                int surface=c.groundY()+1;
                if(surface>=walk){
                    if(surface-walk>2)return BAD;
                    for(int h=0;h<3;h++)out.putIfAbsent(q.atY(walk+h),Blocks.AIR.defaultBlockState());
                    break;
                }
                int step=--walk;
                out.put(q.atY(step),wood.stairs.defaultBlockState().setValue(StairBlock.FACING,dir.getOpposite()));
                for(int y=surface;y<step;y++)out.put(q.atY(y),wood.deck.defaultBlockState());
                for(int h=1;h<=2;h++)out.put(q.atY(step+h),Blocks.AIR.defaultBlockState());
                if(surface==step)break;
            }
        }
        return new Plan(true,Map.copyOf(out));
    }

    private record Span(BlockPos start, Direction axis, int length, int from, int to, int hazard) {
        BlockPos at(int i){return start.relative(axis,i);}
        // Height of the walking surface in half blocks, rather than a block origin.
        int heightAt(int i){
            // A bottom slab rests directly on the pile, one half step above level banks.
            if(from==to)return 2*(from+1)+1;
            return 2*(from+1)+Math.round(2f*(to-from)*i/length);
        }
    }
    static BlockState slab(Block block,int half){
        return block.defaultBlockState().setValue(SlabBlock.TYPE,(half&1)==0?
            net.minecraft.world.level.block.state.properties.SlabType.TOP:
            net.minecraft.world.level.block.state.properties.SlabType.BOTTOM);
    }
    static Plan road(Map<Long,BlockPos> cells,Map<Long,Integer> ground,Set<Long> wet,Timber wood,BoundingBox bounds){
        var out=new LinkedHashMap<BlockPos,BlockState>();
        var spans=new ArrayList<Span>();
        // Seek two dry banks on one continuous lane, never bridge from an unsupported end.
        for(var start:cells.values()){
            int a=ground.getOrDefault(key(start),-10000);
            if(a==-10000 || wet.contains(key(start)))continue;
            for(var axis:List.of(Direction.EAST,Direction.SOUTH)){
                int hazard=0;
                for(int n=1;n<=10;n++){
                    var q=start.relative(axis,n);long k=key(q);
                    if(!cells.containsKey(k))break;
                    int b=ground.getOrDefault(k,-10000);
                    if(wet.contains(k) || b<a-1){
                        hazard=Math.max(hazard,Math.min(16,a-b));
                        continue;
                    }
                    if(n>=2 && Math.abs(a-b)<=1){
                        var run=new Span(start,axis,n,a,b,hazard);
                        boolean clear=true;
                        for(int i=1;i<n;i++){
                            long t=key(run.at(i));
                            if(ground.getOrDefault(t,-10000)>=Math.floorDiv(run.heightAt(i)-1,2)){clear=false;break;}
                        }
                        if(clear)spans.add(run);
                    }
                    break;
                }
            }
        }
        // Resolve competing lanes as whole spans, with stable ties even at intersections.
        spans.sort(Comparator.comparingInt(Span::length).reversed().thenComparingLong(r->key(r.start)).thenComparing(r->r.axis));
        var surface=new HashMap<Long,Integer>();
        var banks=new HashSet<Long>();
        // An inner notch on a ravine floor must not displace a bank-to-bank crossing.
        var decks=new ArrayList<Span>();
        outer:for(var run:spans){
            for(int i=0;i<=run.length;i++){
                long k=key(run.at(i));
                if(surface.containsKey(k) || i>0 && i<run.length && banks.contains(k))continue outer;
            }
            banks.add(key(run.start));banks.add(key(run.at(run.length)));decks.add(run);
            for(int i=1;i<run.length;i++)surface.put(key(run.at(i)),run.heightAt(i));
        }
        var grade=new HashMap<Long,Integer>();
        for(var p:cells.values()){
            long k=key(p);
            if(surface.containsKey(k))continue;
            int g=ground.getOrDefault(k,-10000);
            if(g==-10000 || Math.abs(g-p.getY())>12 || wet.contains(k))return BAD;
            int y=g;
            if(!banks.contains(k)){
                int low=g,high=g;
                for(var side:Direction.Plane.HORIZONTAL){
                    long j=key(p.relative(side));
                    if(surface.containsKey(j)||!ground.containsKey(j))continue;
                    low=Math.min(low,ground.get(j));high=Math.max(high,ground.get(j));
                }
                if(g-low>=2 && high==g)y-=Math.min(1,BuildTuning.STRUCTURES_ROADCUT);
                else if(high-g>=2 && low==g)y++;
            }
            grade.put(k,y);
        }
        // A single transition tread on the low side of a rise, not stairs at every edge.
        for(var p:cells.values()){
            long k=key(p);if(!grade.containsKey(k))continue;
            int y=grade.get(k),walk=2*(y+1);
            if(!banks.contains(k))for(var side:Direction.Plane.HORIZONTAL){
                long j=key(p.relative(side));
                if(grade.getOrDefault(j,y)==y+1){walk++;break;}
            }
            surface.put(k,walk);
            if(y!=ground.get(k))out.put(p.atY(y),Blocks.DIRT_PATH.defaultBlockState());
            if((walk&1)!=0)out.put(p.atY(y+1),slab(Blocks.MUD_BRICK_SLAB,walk));
        }
        for(var run:decks)for(int i=1;i<run.length;i++){
            int h=run.heightAt(i);
            var p=run.at(i).atY(Math.floorDiv(h-1,2));
            out.put(p,slab(wood.slab,h));
            int below=ground.getOrDefault(key(p),-10000);
            if((i==1 || i%3==0 || i==run.length-1) && p.getY()-below<=Math.min(7,BuildTuning.STRUCTURES_SUPPORTDEPTH))
                for(int y=below+1;y<p.getY();y++)out.put(p.atY(y),wood.post.defaultBlockState());
            if(run.hazard>=4)for(var side:List.of(run.axis.getClockWise(),run.axis.getCounterClockWise())){
                var edge=p.relative(side);
                if(cells.containsKey(key(edge)) || !bounds.isInside(edge.atY(bounds.minY())))continue;
                out.putIfAbsent(edge,wood.deck.defaultBlockState());
                out.putIfAbsent(edge.above(),wood.post.defaultBlockState());
            }
        }
        for(var p:cells.values()){
            int h=surface.get(key(p));
            for(var side:Direction.Plane.HORIZONTAL)
                if(Math.abs(h-surface.getOrDefault(key(p.relative(side)),h))>2)return BAD;
            int y=Math.floorDiv(h-1,2);
            for(int i=1;i<=2;i++)out.putIfAbsent(p.atY(y+i),Blocks.AIR.defaultBlockState());
        }
        return new Plan(true,Map.copyOf(out));
    }

    private static long key(BlockPos p){return ((long)p.getX()<<32)|(p.getZ()&0xffffffffL);}
    static double height(WorldGenLevel world,BlockPos p){
        var shape=world.getBlockState(p).getCollisionShape(world,p);
        return shape.isEmpty()?0:shape.max(Direction.Axis.Y);
    }
    // The projected vanilla template, road edits and late clearance share this mask.
    // Scope it to the street call, not the server thread or the lifetime of a world.
    private static final ScopedValue<List<BoundingBox>> PROTECTED=ScopedValue.newInstance();
    public static boolean inProtectedStreet(){return PROTECTED.isBound();}
    public static boolean protectedRoadCell(BlockPos p){
        if(PROTECTED.isBound())for(var box:PROTECTED.get())if(box.isInside(p))return true;
        return false;
    }
    static List<BoundingBox> buildings(net.minecraft.world.level.StructureManager manager,
                                       net.minecraft.world.level.ChunkPos chunk){
        var boxes=new ArrayList<BoundingBox>();
        for(var start:manager.startsForStructure(chunk.x(),chunk.z(),s->
                s instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure j &&
                j.getStartPool().unwrapKey().map(k->k.identifier().getPath().startsWith("village/")).orElse(false))){
            for(var part:start.getPieces()){
                if(!(part instanceof PoolElementStructurePiece piece) ||
                   !(piece.getElement() instanceof SinglePoolElement pool) || pool.getTemplateLocation()==null ||
                   !house(pool.getTemplateLocation().getPath()))continue;
                var b=piece.getBoundingBox();
                if(!b.intersects(chunk.getMinBlockX(),chunk.getMinBlockZ(),chunk.getMaxBlockX(),chunk.getMaxBlockZ()))continue;
                boxes.add(new BoundingBox(b.minX(),b.minY()-BuildTuning.STRUCTURES_SUPPORTDEPTH,b.minZ(),
                    b.maxX(),b.maxY(),b.maxZ()));
            }
        }
        return boxes;
    }
    public static void streetScope(PoolElementStructurePiece piece,net.minecraft.world.level.StructureManager manager,
                                   net.minecraft.world.level.ChunkPos chunk,Runnable place){
        if(piece.getElement() instanceof SinglePoolElement pool && pool.getTemplateLocation()!=null &&
                street(pool.getTemplateLocation().getPath())){
            var boxes=buildings(manager,chunk);
            if(!boxes.isEmpty()){ScopedValue.where(PROTECTED,boxes).run(place);return;}
        }
        place.run();
    }

    // Repeat only the original clearance mask after the last decoration step.
    static void finish(IslandChunkGenerator gen,WorldGenLevel world,net.minecraft.world.level.StructureManager manager,
                       net.minecraft.world.level.ChunkPos chunk){
        var reserved=buildings(manager,chunk);
        for(var start:manager.startsForStructure(chunk.x(),chunk.z(),s->
                s instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure j &&
                j.getStartPool().unwrapKey().map(k->k.identifier().getPath().startsWith("village/")).orElse(false))){
            for(var part:start.getPieces()){
                if(!(part instanceof PoolElementStructurePiece piece) ||
                   !(piece.getElement() instanceof SinglePoolElement pool) || pool.getTemplateLocation()==null ||
                   !(house(pool.getTemplateLocation().getPath())||street(pool.getTemplateLocation().getPath())) ||
                   !piece.getBoundingBox().intersects(chunk.getMinBlockX(),chunk.getMinBlockZ(),chunk.getMaxBlockX(),chunk.getMaxBlockZ()))continue;
                var plan=plan(gen.terrainIndex(),piece);
                plan.planks.forEach((p,state)->{
                    if(!state.isAir() || p.getX()>>4!=chunk.x() || p.getZ()>>4!=chunk.z())return;
                    if(street(pool.getTemplateLocation().getPath()))
                        for(var b:reserved)if(b.isInside(p))return;
                    var old=world.getBlockState(p);
                    if(!old.hasBlockEntity() && (old.is(Blocks.SNOW)||old.is(Blocks.SHORT_GRASS)||old.is(Blocks.TALL_GRASS)
                        ||old.is(net.minecraft.tags.BlockTags.LEAVES)||old.is(Blocks.VINE)))world.setBlock(p,state,2);
                });
            }
        }
    }
    public static void place(IslandChunkGenerator gen,PoolElementStructurePiece piece,WorldGenLevel world,BoundingBox clip){
        var plan=plan(gen.terrainIndex(),piece);if(!plan.valid)return;
        boolean road=piece.getElement() instanceof SinglePoolElement e && e.getTemplateLocation()!=null
            && street(e.getTemplateLocation().getPath());
        // Only template air or projected road headroom may be excavated.
        for(int pass=0;pass<4;pass++)for(var edit:plan.planks.entrySet()){
            var p=edit.getKey();var state=edit.getValue();
            boolean fence=state.getBlock() instanceof FenceBlock;
            if((state.isAir()?0:fence?3:state.getBlock() instanceof StairBlock || state.is(Blocks.MUD_BRICK_SLAB)?2:1)!=pass || !clip.isInside(p))continue;
            var old=world.getBlockState(p);
            if(old.hasBlockEntity() || road && protectedRoadCell(p))continue;
            boolean natural=old.is(Blocks.DIRT)||old.is(Blocks.GRASS_BLOCK)||old.is(Blocks.STONE)
                ||old.is(Blocks.SAND)||old.is(Blocks.GRAVEL)||old.is(Blocks.COARSE_DIRT)
                ||old.is(Blocks.PODZOL)||old.is(Blocks.SNOW_BLOCK)||old.is(Blocks.SNOW)
                ||old.is(Blocks.SHORT_GRASS)||old.is(Blocks.TALL_GRASS);
            if(state.isAir()){
                if(road && old.is(net.minecraft.tags.BlockTags.LEAVES))world.setBlock(p,state,2);
                if(natural || road && old.is(Blocks.DIRT_PATH))world.setBlock(p,state,2);
                continue;
            }
            if(road && fence && !plan.planks.containsKey(p.above()) &&
                    !world.getBlockState(p.below()).is(net.minecraft.tags.BlockTags.PLANKS))continue;
            if(road && state.is(Blocks.MUD_BRICK_SLAB) && height(world,p.below())<.875)continue;
            if(state.getBlock() instanceof StairBlock){
                double base=height(world,p.below());
                if(base<.875 || !world.getBlockState(p.above()).isAir() || !world.getBlockState(p.above(2)).isAir())continue;
                if(road){
                    var uphill=p.relative(state.getValue(StairBlock.FACING));
                    if(!clip.isInside(uphill)){
                        // Neighboring chunks may not have placed their paths yet.
                        if(!plan.planks.containsKey(uphill.above()))continue;
                    }else if(height(world,uphill)<.875)continue;
                }
            }
            if(old.isAir() || road && (old.is(Blocks.WATER) && (fence || state.getBlock() instanceof SlabBlock ||
                    state.is(net.minecraft.tags.BlockTags.PLANKS)) || !fence && (natural || old.is(Blocks.DIRT_PATH)
                    || old.is(net.minecraft.tags.BlockTags.PLANKS) && state.getBlock() instanceof SlabBlock)))
                world.setBlock(p,state,2);
        }
    }
}
