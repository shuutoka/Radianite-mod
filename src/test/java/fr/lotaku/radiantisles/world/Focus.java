package fr.lotaku.radiantisles.world;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
public class Focus {
 static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
 public static void main(String[] args){
  net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
  var a=new BoundingBox(0,0,0,5,7,5);
  assert SiteReservations.near(a,new BoundingBox(29,0,0,34,8,5),24,5,5);
  assert !SiteReservations.near(a,new BoundingBox(30,0,0,35,8,5),24,5,5);
  assert !SiteReservations.near(a,new BoundingBox(0,40,0,5,46,5),24,5,5);
  assert SiteReservations.near(a,new BoundingBox(0,18,0,5,24,5),48,5,24);
  var cells=new HashMap<Long,BlockPos>();var land=new HashMap<Long,Integer>();
  for(int x=12;x<=20;x++)for(int z=-1;z<=1;z++){
   cells.put(key(x,z),new BlockPos(x,70,z));
   if(x<14||x>18)land.put(key(x,z),70);
  }
  var bounds=new BoundingBox(12,65,-2,20,76,2);
  var bridge=VillageDeck.road(cells,land,Set.of(),VillageDeck.OAK,bounds);
  assert bridge.valid();
  for(int x=14;x<=18;x++)for(int z=-1;z<=1;z++){
   assert bridge.planks().get(new BlockPos(x,70,z)).is(Blocks.OAK_PLANKS);
   assert bridge.planks().get(new BlockPos(x,71,z)).isAir();
  }
  for(int z:new int[]{-2,2})assert bridge.planks().get(new BlockPos(16,71,z)).is(Blocks.OAK_FENCE);
  land.clear();assert !VillageDeck.road(cells,land,Set.of(),VillageDeck.OAK,bounds).valid();
  System.out.println("PASS: distance, stacked, lava, bridge, side rails and unsupported span");
 }
}
