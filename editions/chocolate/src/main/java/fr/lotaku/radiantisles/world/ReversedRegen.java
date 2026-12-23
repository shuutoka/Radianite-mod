package fr.lotaku.radiantisles.world;

import net.minecraft.world.entity.*;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.*;

public final class ReversedRegen {
    private ReversedRegen(){}
    public static boolean eligible(LivingEntity target,MobEffectInstance instance){
        return BuildTuning.GAMEPLAY_UNDEADREGENERATIONDAMAGE && instance.is(MobEffects.REGENERATION)
            && target.getType()!=EntityTypes.WITHER && target.getType()!=EntityTypes.ENDER_DRAGON
            && target.is(EntityTypeTags.UNDEAD) && IslandChunkGenerator.active(target.level());
    }
}
