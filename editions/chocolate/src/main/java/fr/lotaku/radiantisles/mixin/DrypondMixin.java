package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import fr.lotaku.radiantisles.world.MapPreviewContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.*;

@Mixin(BrushableBlockEntity.class)
abstract class DrypondMixin {
    @Shadow private ResourceKey<LootTable> lootTable;
    @WrapMethod(method="unpackLootTable")
    private void radiant$brush(ServerLevel level, LivingEntity player, ItemInstance tool,Operation<Void> original){
        if(fr.lotaku.radiantisles.world.IslandChunkGenerator.active(level) && lootTable!=null && lootTable.identifier().toString().equals("radiant_isles:archaeology/drypond")){
            ScopedValue.where(MapPreviewContext.DRYPOND,true).run(()->original.call(level,player,tool));
        }else original.call(level,player,tool);
    }
}
