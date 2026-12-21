package fr.lotaku.radiantisles.world;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class PotionStacks {
    private PotionStacks(){}

    // The per-stack component is serialized and synchronized by Minecraft.
    // Never edit the global Item or its default components.
    public static void prepare(Level level,ItemStack stack){
        if(stack.isEmpty())return;
        int limit=stack.is(Items.POTION)?BuildTuning.GAMEPLAY_DRINKABLESTACK:
            stack.is(Items.SPLASH_POTION)?BuildTuning.GAMEPLAY_SPLASHSTACK:1;
        if(limit>1 && stack.getMaxStackSize()==1 && !stack.has(DataComponents.MAX_DAMAGE)
                && IslandChunkGenerator.active(level))stack.set(DataComponents.MAX_STACK_SIZE,limit);
    }
}
