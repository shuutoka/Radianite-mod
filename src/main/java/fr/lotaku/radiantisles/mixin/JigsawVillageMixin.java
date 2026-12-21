package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep vanilla village pieces and loot, with a plan that fits on the chosen island. */
@Mixin(JigsawStructure.class)
abstract class JigsawVillageMixin {
    @WrapOperation(method = "findGenerationPoint", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/pools/JigsawPlacement;addPieces(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/core/BlockPos;ZLjava/util/Optional;Lnet/minecraft/world/level/levelgen/structure/structures/JigsawStructure$MaxDistance;Lnet/minecraft/world/level/levelgen/structure/pools/alias/PoolAliasLookup;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)Ljava/util/Optional;"))
    private Optional<Structure.GenerationStub> radiant$fitVillage(Structure.GenerationContext context,
            Holder<StructureTemplatePool> pool, Optional<Identifier> start, int depth, BlockPos origin,
            boolean expand, Optional<Heightmap.Types> projection, JigsawStructure.MaxDistance distance,
            PoolAliasLookup aliases, DimensionPadding padding, LiquidSettings liquid,
            Operation<Optional<Structure.GenerationStub>> original) {
        if(context.chunkGenerator() instanceof IslandChunkGenerator islands && islands.lowerCity((Structure)(Object)this)){
            if(context.biomeResolver().getNoiseBiome(origin.getX()>>2,origin.getY()>>2,origin.getZ()>>2)
                    .is(net.minecraft.world.level.biome.Biomes.DEEP_DARK)){
                var high=original.call(context,pool,start,depth,origin,expand,projection,distance,aliases,padding,liquid);
                if(high.isPresent() && context.isValidBiome(high.get()))return high;
            }
            return original.call(context,pool,start,depth,origin.atY(islands.getMinY()+46),expand,projection,distance,aliases,padding,liquid);
        }
        if (context.chunkGenerator() instanceof IslandChunkGenerator islands && pool.unwrapKey().map(key ->
                key.identifier().getNamespace().equals("minecraft") && key.identifier().getPath().startsWith("village/"))
                .orElse(false)) {
            int radius = islands.villageRadius(context.chunkPos());
            depth = radius < 34 ? Math.min(depth,4) : Math.min(7,depth+(radius>72?2:0));
            // Try real vanilla layouts at this site before giving up on an otherwise viable island.
            int target=radius<32?2:radius<49?5:radius<73?8:radius<95?12:20;
            int bestScore=Integer.MIN_VALUE;
            Optional<Structure.GenerationStub> best=Optional.empty();
            for(int attempt=0;attempt<8;attempt++){
                int fit=Math.max(22,radius-attempt*2);
                var limit=new JigsawStructure.MaxDistance(Math.min(fit,116),distance.vertical());
                Optional<Structure.GenerationStub> proposal=original.call(context,pool,start,Math.max(3,depth-attempt/3),origin,expand,projection,limit,aliases,padding,liquid);
                if(proposal.isEmpty())continue;
                var stub=proposal.get();
                if(!context.isValidBiome(stub))continue;
                var layout=fr.lotaku.radiantisles.world.VillageLayout.assess(stub.getPiecesBuilder());
                if(layout.buildings()==0 || layout.score()<=bestScore)continue;
                // A failed proposal retries the vanilla pools, including smaller house variants.
                var pieces=layout.pieces();
                int homes=islands.villageHomes(pieces,(Structure)(Object)this,context);
                if(homes<1)continue;
                bestScore=layout.score();
                best=Optional.of(new Structure.GenerationStub(stub.position(),com.mojang.datafixers.util.Either.right(pieces)));
                if(homes>=target && layout.roadLength()<=12*layout.buildings())return best;
            }
            return best;
        }
        return original.call(context, pool, start, depth, origin, expand, projection, distance, aliases, padding, liquid);
    }
}
