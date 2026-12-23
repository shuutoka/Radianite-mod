package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import fr.lotaku.radiantisles.world.AdaptiveVillage;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
abstract class StreetSocketMixin {
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private int maxDepth;
    // The second read limits child scheduling, not pool selection. Permit one
    // resident pass for a house attached at a terminal street connector.
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="tryPlacingChildren",
        at=@At(value="FIELD",target="Lnet/minecraft/world/level/levelgen/structure/pools/JigsawPlacement$Placer;maxDepth:I",ordinal=1))
    private int radiant$residents(int limit,@Local(index=33) StructurePoolElement element){
        return AdaptiveVillage.CURRENT.isBound() && !AdaptiveVillage.building(element).isEmpty()?limit+1:limit;
    }

    // Minecraft 26.3: resolved primary pool and combined shuffled choices, before iteration.
    @Inject(method="tryPlacingChildren",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate$JigsawBlockInfo;placementPriority()I"))
    private void radiant$socket(CallbackInfo ci,@Local(argsOnly=true,ordinal=0) int depth,@Local(index=26) Holder<StructureTemplatePool> pool,
                                @Local(index=30) List<StructurePoolElement> choices){
        if(AdaptiveVillage.CURRENT.isBound())AdaptiveVillage.CURRENT.get().infill(pool,choices,depth,maxDepth);
    }

    @WrapOperation(method="tryPlacingChildren",at=@At(value="INVOKE",target="Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"))
    private boolean radiant$plot(VoxelShape a,VoxelShape b,BooleanOp op,Operation<Boolean> original,
                                  @Local(index=33) StructurePoolElement element,@Local(index=51) BoundingBox bounds){
        boolean collision=original.call(a,b,op);
        return AdaptiveVillage.CURRENT.isBound()?AdaptiveVillage.CURRENT.get().blocked(collision,element,bounds):collision;
    }
}
