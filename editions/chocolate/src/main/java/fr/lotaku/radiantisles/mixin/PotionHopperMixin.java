package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(HopperBlockEntity.class)
abstract class PotionHopperMixin {
    @WrapMethod(method="tryMoveInItem")
    private static ItemStack radiant$insert(Container from,Container to,ItemStack stack,int slot,Direction face,Operation<ItemStack> original){
        if(to instanceof BlockEntity block){
            PotionStacks.prepare(block.getLevel(),stack);
            if(slot<3 && block instanceof BrewingStandBlockEntity && stack.getCount()>1 &&
                    IslandChunkGenerator.active(block.getLevel())){
                if(original.call(from,to,stack.copyWithCount(1),slot,face).isEmpty())stack.shrink(1);
                return stack;
            }
        }
        return original.call(from,to,stack,slot,face);
    }
}
