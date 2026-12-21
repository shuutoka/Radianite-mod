package fr.lotaku.radiantisles.mixin;

import java.util.List;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fr.lotaku.radiantisles.world.VillageDeck;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureTemplate.class)
abstract class RoadProjectionMixin {
    @ModifyReturnValue(method="processBlockInfos",at=@At("RETURN"))
    private static List<StructureBlockInfo> radiant$keepBuildings(List<StructureBlockInfo> blocks){
        if(VillageDeck.inProtectedStreet()){
            blocks=new java.util.ArrayList<>(blocks);
            blocks.removeIf(cell->VillageDeck.protectedRoadCell(cell.pos()));
        }
        return blocks;
    }
}
