package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.*;
@Mixin(Villager.class)
abstract class ClericMixin implements Healer {
    @Unique private final VillageSkills radiant$skills=new VillageSkills();
    @Inject(method="customServerAiStep",at=@At("TAIL"))
    private void radiant$step(ServerLevel l,CallbackInfo ci){radiant$skills.tick(l,(Villager)(Object)this);}
    @Inject(method="rewardTradeXp",at=@At("HEAD"))
    private void radiant$reward(MerchantOffer offer,CallbackInfo ci){VillageSkills.trade((Villager)(Object)this,offer);}
    public void radiant$work(ServerLevel l){radiant$skills.work(l,(Villager)(Object)this);}
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void radiant$save(ValueOutput out,CallbackInfo ci){radiant$skills.save(out);}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void radiant$load(ValueInput in,CallbackInfo ci){radiant$skills.load(in);}
}
