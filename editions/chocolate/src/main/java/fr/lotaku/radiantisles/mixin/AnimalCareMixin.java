package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.animal.golem.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.effect.*;

@Mixin(AgeableMob.class)
abstract class AnimalCareMixin implements Feeding {
    @Unique private long radiant$fed;
    public boolean radiant$feed(long time) {
        var a=(AgeableMob)(Object)this;
        if(time<radiant$fed || a.getAge()>=0 || a.isAgeLocked() || !IslandChunkGenerator.active(a.level()))return false;
        a.setAge(a.getAge()+Math.max(1,-a.getAge()*GAMEPLAY_GROWTHPERCENT/100));
        radiant$fed=time+GAMEPLAY_FEEDCOOLDOWN;
        return true;
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void radiant$saveFeed(ValueOutput out,CallbackInfo ci){
        if(radiant$fed>0)out.putLong("RadianiteFeedReady",radiant$fed);
    }
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void radiant$loadFeed(ValueInput in,CallbackInfo ci){radiant$fed=in.getLongOr("RadianiteFeedReady",0);}
}
