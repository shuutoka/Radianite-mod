package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.lotaku.radiantisles.world.HostileBalance;
import fr.lotaku.radiantisles.world.LocalPopulation;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Scope: the ordinary per-chunk natural spawn loop, not other spawn reasons. */
@Mixin(NaturalSpawner.class)
abstract class HostileSpawnMixin {
    @WrapOperation(method="spawnForChunk",at=@At(value="INVOKE",target=
            "Lnet/minecraft/world/level/NaturalSpawner;spawnCategoryForChunk(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V"))
    private static void radiant$balance(MobCategory category, ServerLevel level, LevelChunk chunk,
            NaturalSpawner.SpawnPredicate original, NaturalSpawner.AfterSpawnCallback after, Operation<Void> invoke) {
        if(category==MobCategory.MONSTER
                && level.getChunkSource().getGenerator() instanceof IslandChunkGenerator islands) {
            var settings=fr.lotaku.radiantisles.world.MobSettings.get(level);
            if(!settings.enabled()){invoke.call(category,level,chunk,original,after);return;}
            if(!settings.adaptive()){
                invoke.call(category,level,chunk,(NaturalSpawner.SpawnPredicate)(type,world,pos,source)->
                    original.test(type,world,pos,source) && LocalPopulation.allow(settings,world,pos),
                    (NaturalSpawner.AfterSpawnCallback)(mob,source)->{
                        after.run(mob,source);
                        LocalPopulation.success(settings,level,mob);
                    });
                return;
            }
            int density=settings.density();
            invoke.call(category,level,chunk,(NaturalSpawner.SpawnPredicate)(type,world,pos,source)->
                    original.test(type,world,pos,source) && HostileBalance.allow(islands,world,pos,density),after);
        } else invoke.call(category,level,chunk,original,after);
    }
}
