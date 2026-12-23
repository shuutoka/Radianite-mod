package fr.lotaku.radiantisles.world;

import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

/** Score complete vanilla proposals. Do not edit the coordinates of linked pieces. */
public record VillageLayout(StructurePiecesBuilder pieces,int buildings,int roadLength,int score) {
    private static String path(StructurePiece p){
        if(p instanceof PoolElementStructurePiece pool && pool.getElement() instanceof SinglePoolElement e
                && e.getTemplateLocation()!=null)return e.getTemplateLocation().getPath();
        return "";
    }

    private static int length(StructurePiece p){
        var b=p.getBoundingBox();
        return Math.max(b.getXSpan(),b.getZSpan());
    }

    public static VillageLayout assess(StructurePiecesBuilder source){
        var all=source.build().pieces();
        var result=new StructurePiecesBuilder();
        int buildings=0,roads=0,services=0;
        // A child’s first junction points back into its parent. Walk leaves first;
        // retain ambiguous links, non-road features and their entire approach.
        var removed=new java.util.HashSet<StructurePiece>();
        var lost=new java.util.HashMap<StructurePiece,Integer>();
        if(all.size()<=256)for(int i=all.size()-1;i>0;i--){
            var piece=all.get(i);
            if(!(piece instanceof PoolElementStructurePiece pool))continue;
            String name=path(piece);
            if(!VillageDeck.street(name) || pool.getJunctions().isEmpty())continue;
            int links=pool.getJunctions().size()-lost.getOrDefault(piece,0);
            var ends=new java.util.ArrayList<StructurePiece>();
            for(int j=i+1;j<all.size() && links>1;j++){
                var cap=all.get(j);
                if(!(cap instanceof PoolElementStructurePiece end) || end.getJunctions().size()!=1
                        || !path(cap).contains("/terminators/") || removed.contains(cap))continue;
                if(parent(all,j,end)==piece){ends.add(cap);links--;}
            }
            if(links!=1)continue;
            var parent=parent(all,i,pool);
            if(parent==null || !VillageDeck.street(path(parent)))continue;
            removed.add(piece);
            removed.addAll(ends);
            lost.merge(parent,1,Integer::sum);
        }
        for(var piece:all){
            if(removed.contains(piece))continue;
            String name=path(piece);
            if(VillageDeck.street(name)){
                roads+=length(piece);
            }else if(VillageDeck.house(name)){
                if(name.contains("_farm") || name.contains("animal_pen") || name.contains("stable"))services++;
                else if(!name.contains("accessory") && !name.contains("meeting_point"))buildings++;
            }
            result.addPiece(piece);
        }
        int excess=Math.max(0,roads-18*buildings-6*services);
        return new VillageLayout(result,buildings,roads,65*buildings+6*services-roads-2*excess);
    }

    private static StructurePiece parent(java.util.List<StructurePiece> all,int index,PoolElementStructurePiece child){
        var joint=child.getJunctions().getFirst();
        StructurePiece found=null;
        for(int i=0;i<index;i++){
            var b=all.get(i).getBoundingBox();
            if(joint.getSourceX()<b.minX() || joint.getSourceX()>b.maxX() ||
               joint.getSourceZ()<b.minZ() || joint.getSourceZ()>b.maxZ())continue;
            if(found!=null)return null;
            found=all.get(i);
        }
        return found;
    }
}
