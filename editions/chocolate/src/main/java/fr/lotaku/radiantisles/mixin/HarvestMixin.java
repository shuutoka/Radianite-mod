package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import java.util.List;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
@Mixin(Block.class)
abstract class HarvestMixin {
    @Inject(method="getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;",at=@At("RETURN"))
    private static void radiant$harvest(BlockState state,ServerLevel l,BlockPos pos,BlockEntity block,
            Entity user,ItemInstance tool,CallbackInfoReturnable<List<ItemStack>> result){
        if(!GAMEPLAY_FORTUNEWHEAT || !state.is(Blocks.WHEAT) || !((CropBlock)Blocks.WHEAT).isMaxAge(state)
                || tool==null || !(tool.is(ItemTags.AXES)||tool.is(ItemTags.HOES)) || !IslandChunkGenerator.active(l))return;
        var fortune=l.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        int rank=tool.getOrDefault(DataComponents.ENCHANTMENTS,ItemEnchantments.EMPTY).getLevel(fortune);
        if(rank<=0)return;
        int cap=rank==1?GAMEPLAY_WHEATMAX1:rank==2?GAMEPLAY_WHEATMAX2:GAMEPLAY_WHEATMAX3;
        for(var drop:result.getReturnValue())if(drop.is(Items.WHEAT)){
            drop.grow(l.getRandom().nextInt(cap));break;
        }
    }
}
