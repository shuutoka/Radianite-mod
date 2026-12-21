package fr.lotaku.radiantisles.world;

import net.minecraft.world.level.biome.BiomeManager;

public final class MapPreviewContext {
    public static final ScopedValue<BiomeManager> BIOMES = ScopedValue.newInstance();

    public static final ScopedValue<Boolean> DRYPOND = ScopedValue.newInstance();
    private MapPreviewContext() {}
}
