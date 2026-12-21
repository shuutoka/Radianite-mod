package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import static fr.lotaku.radiantisles.world.BuildTuning.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

@Mixin(AnvilMenu.class)
abstract class IslandAnvilMixin extends AbstractContainerMenu {
    @Unique private DataSlot radiant$limit;
    protected IslandAnvilMixin(MenuType<?> type,int id){super(type,id);}

    // Synchronize this menu's cap, including for client-side rename previews.
    @Inject(method="<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",at=@At("RETURN"))
    private void radiant$limit(int id,Inventory inventory,ContainerLevelAccess access,CallbackInfo ci){
        radiant$limit=addDataSlot(DataSlot.standalone());
        if(IslandChunkGenerator.active(inventory.player.level()))radiant$limit.set(GAMEPLAY_ANVILMAXCOST);
    }

    // Only the final clamped sum, after compatibility checks and before the 40-level rejection.
    @ModifyArg(method="createResult",at=@At(value="INVOKE",target="Lnet/minecraft/world/inventory/DataSlot;set(I)V",ordinal=5),index=0)
    private int radiant$cost(int price){
        int limit=radiant$limit==null?0:radiant$limit.get();
        return limit>0?Math.min(limit,price):price;
    }

    @WrapOperation(method="lambda$onTake$0",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean radiant$wear(BlockState state,TagKey<Block> tag,Operation<Boolean> original,
            @com.llamalad7.mixinextras.sugar.Local(argsOnly=true) Level level){
        return !(GAMEPLAY_PROTECTINTACTANVIL && state.is(Blocks.ANVIL) && IslandChunkGenerator.active(level))
            && original.call(state,tag);
    }
}
