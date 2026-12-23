package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SequenceFunction.class)
abstract class CampRewardMixin {
    @Shadow @Final private HolderSet<LootItemFunction> functions;

    // The vanilla sequence discards an unsuccessful explorer map at its last step.
    @Inject(method="run",at=@At("HEAD"),cancellable=true)
    private void radiant$camp(ItemStack stack,LootContext context,CallbackInfoReturnable<ItemStack> result){
        if(!stack.is(Items.ABANDONED_CAMP_MAP) ||
            !(context.getLevel().getChunkSource().getGenerator() instanceof IslandChunkGenerator islands) ||
            functions.stream().noneMatch(f->f.value() instanceof ExplorationMapFunction))return;
        var origin=context.getOptional(LootContextParams.ORIGIN);
        result.setReturnValue(origin==null?new ItemStack(Items.MAP):
            islands.campAtlas.reward(context.getLevel(),BlockPos.containing(origin),context.getRandom()));
    }
}
