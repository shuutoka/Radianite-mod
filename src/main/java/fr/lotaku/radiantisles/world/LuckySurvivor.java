package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.animal.golem.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.effect.*;
import java.util.*;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Direction;
import com.mojang.serialization.Codec;
/** Keep the ownership lock even when the golem is outside ticking chunks. */
public final class LuckySurvivor extends SavedData {
    private final Map<String,String> active=new HashMap<>();
    private static final String PREFIX="radiant_isles.survivor.";
    private static final SavedDataType<LuckySurvivor> TYPE=new SavedDataType<>(
        Identifier.fromNamespaceAndPath("radiant_isles","snow_guards"),LuckySurvivor::new,
        Codec.unboundedMap(Codec.STRING,Codec.STRING).xmap(m->{
            var data=new LuckySurvivor();data.active.putAll(m);return data;
        },s->s.active),null);
    public static boolean summon(ServerLevel l,Villager v){
        if(!IslandChunkGenerator.active(l) || !v.isAlive() || v.isBaby()
                || !v.getVillagerData().profession().is(VillagerProfession.NITWIT)
                || v.getRandom().nextInt(100)>=GAMEPLAY_NITWITCHANCE)return false;
        String id=v.getUUID().toString();
        var data=l.getDataStorage().computeIfAbsent(TYPE);
        if(data.active.containsKey(id))return false;
        var guard=EntityTypes.SNOW_GOLEM.create(l,EntitySpawnReason.MOB_SUMMONED);
        if(guard==null)return false;
        for(int i=0;i<12;i++){
            var p=v.blockPosition().offset(v.getRandom().nextInt(7)-3,i%3-1,v.getRandom().nextInt(7)-3);
            if(!l.hasChunkAt(p) || !l.getWorldBorder().isWithinBounds(p) ||
                    !l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP)
                    || !l.getFluidState(p).isEmpty() || !l.getFluidState(p.above()).isEmpty())continue;
            guard.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);
            if(!l.noCollision(guard) || !l.getEntities(guard,guard.getBoundingBox(),e->e instanceof LivingEntity).isEmpty())continue;
            guard.addTag(PREFIX+id);
            if(!l.addFreshEntity(guard))return false;
            data.active.put(id,guard.getUUID().toString());data.setDirty();return true;
        }
        return false;
    }
    public static void died(SnowGolem guard,ServerLevel l){
        for(String tag:guard.entityTags())if(tag.startsWith(PREFIX)){
            var world=l.getServer().overworld();
            if(!IslandChunkGenerator.active(world))return;
            var data=world.getDataStorage().computeIfAbsent(TYPE);
            if(data.active.remove(tag.substring(PREFIX.length()),guard.getUUID().toString()))data.setDirty();
        }
    }
}
