package fr.lotaku.radiantisles.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import static fr.lotaku.radiantisles.world.MobSettings.Key.*;

/** Server-thread state scoped to a single level. Live counts are never cached. */
public final class LocalPopulation {
    private record Arrival(long tick,BlockPos pos){}
    private final ArrayDeque<Arrival> history=new ArrayDeque<>();
    private final HashMap<Long,ArrayDeque<Arrival>> buckets=new HashMap<>();
    private static final int MAX_HISTORY=16384;
    private static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
    private static long cell(BlockPos p){return key(p.getX()>>5,p.getZ()>>5);}
    void clear(){history.clear();buckets.clear();}
    static boolean regulated(MobSettings s,int y){
        return !s.on(altitude) || s.on(y<s.value(miny)?regulatebelow:y>s.value(maxy)?regulateabove:regulatecentral);
    }
    private void expire(long tick,int window){
        while(!history.isEmpty() && tick-history.getFirst().tick>=window)evict();
    }
    private void evict(){
        long k=cell(history.removeFirst().pos);
        var queue=buckets.get(k);
        queue.removeFirst();
        if(queue.isEmpty())buckets.remove(k);
    }
    void record(MobSettings s,long tick,BlockPos pos){
        if(!s.on(replenishment)||!regulated(s,pos.getY()))return;
        expire(tick,s.value(windowticks));
        if(history.size()>=MAX_HISTORY)evict();
        var arrival=new Arrival(tick,pos.immutable());
        history.addLast(arrival);
        buckets.computeIfAbsent(cell(pos),k->new ArrayDeque<>()).addLast(arrival);
    }
    boolean withinBudget(MobSettings s,long tick,BlockPos pos){
        if(!s.on(replenishment))return true;
        expire(tick,s.value(windowticks));
        int r=s.value(budgetradius),remaining=s.value(budget);
        if(history.size()<remaining)return true;
        for(int x=(pos.getX()-r)>>5;x<=(pos.getX()+r)>>5;x++)
            for(int z=(pos.getZ()-r)>>5;z<=(pos.getZ()+r)>>5;z++){
                var entries=buckets.get(key(x,z));
                if(entries!=null)for(var a:entries)if(pos.distSqr(a.pos)<=r*r && --remaining==0)return false;
            }
        return true;
    }
    private static boolean monster(Mob m){
        return m.isAlive() && m.getType().getCategory()==MobCategory.MONSTER
                && !m.isPersistenceRequired() && !m.requiresCustomPersistence();
    }
    public static void success(MobSettings s,ServerLevel world,Mob mob){
        if(!mob.isRemoved() && mob.getType().getCategory()==MobCategory.MONSTER)
            s.local.record(s,world.getGameTime(),mob.blockPosition());
    }
    public static boolean allow(MobSettings s,ServerLevel level,BlockPos p){
        int y=p.getY();
        if(!regulated(s,y))return true;
        if(!s.local.withinBudget(s,level.getGameTime(),p))return false;
        int x=p.getX()>>4,z=p.getZ()>>4;
        if(s.on(chunk)){
            int v=s.value(verticalradius);
            int lo=v==0?level.getMinY():y-v,hi=v==0?level.getMaxY():y+v;
            if(s.on(altitude)){
                if(!s.on(regulatebelow))lo=Math.max(lo,s.value(miny));
                if(!s.on(regulateabove))hi=Math.min(hi,s.value(maxy));
            }
            var box=new AABB(x*16,lo,z*16,x*16+16,hi+1,z*16+16);
            int left=s.value(chunklimit);
            for(var m:level.getEntitiesOfClass(Mob.class,box,LocalPopulation::monster)){
                int my=m.getBlockY();
                if((m.getBlockX()>>4)==x && (m.getBlockZ()>>4)==z && my>=lo && my<=hi
                        && regulated(s,my) && --left==0)return false;
            }
        }
        if(s.on(proximity)){
            int r=s.value(radius),left=s.value(proximitylimit);
            var box=new AABB(p).inflate(r);
            for(var m:level.getEntitiesOfClass(Mob.class,box,LocalPopulation::monster))
                if(regulated(s,m.getBlockY()) && m.distanceToSqr(p.getX()+.5,y,p.getZ()+.5)<=r*r && --left==0)return false;
        }
        return true;
    }
}
