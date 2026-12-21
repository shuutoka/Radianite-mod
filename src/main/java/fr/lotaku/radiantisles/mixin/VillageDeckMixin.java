package fr.lotaku.radiantisles.mixin;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.VillageDeck;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
@Mixin(PoolElementStructurePiece.class)
abstract class VillageDeckMixin {
    @WrapMethod(method="postProcess")
    private void radiant$deck(WorldGenLevel world,StructureManager manager,ChunkGenerator gen,RandomSource random,
                               BoundingBox clip,ChunkPos pos,BlockPos pivot,Operation<Void> original){
        if(!(gen instanceof IslandChunkGenerator islands)){
            original.call(world,manager,gen,random,clip,pos,pivot);
            return;
        }
        var piece=(PoolElementStructurePiece)(Object)this;
        VillageDeck.streetScope(piece,manager,pos,()->{
            original.call(world,manager,gen,random,clip,pos,pivot);
            VillageDeck.place(islands,piece,world,clip);
        });
    }
}
