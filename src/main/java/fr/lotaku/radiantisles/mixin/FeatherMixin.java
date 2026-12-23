package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.*;
@Mixin(Chicken.class)
abstract class FeatherMixin {
    @Unique private int radiant$remaining;
    @Inject(method="aiStep",at=@At("TAIL"))
    private void radiant$molt(CallbackInfo ci){
        var c=(Chicken)(Object)this;
        if(!GAMEPLAY_FEATHERS || !(c.level() instanceof ServerLevel l) || c.isBaby()
                || !c.isAlive() || !IslandChunkGenerator.active(l))return;
        if(radiant$remaining>0 && --radiant$remaining==0)c.spawnAtLocation(l,Items.FEATHER);
        if(radiant$remaining<=0)radiant$remaining=GAMEPLAY_FEATHERMINTICKS+
                c.getRandom().nextInt(GAMEPLAY_FEATHERMAXTICKS-GAMEPLAY_FEATHERMINTICKS+1);
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void radiant$saveMolt(ValueOutput out,CallbackInfo ci){
        if(radiant$remaining>0)out.putInt("RadianiteMolt",radiant$remaining);
    }
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void radiant$loadMolt(ValueInput in,CallbackInfo ci){radiant$remaining=in.getIntOr("RadianiteMolt",0);}
}
