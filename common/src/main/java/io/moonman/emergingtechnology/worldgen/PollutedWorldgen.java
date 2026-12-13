package io.moonman.emergingtechnology.worldgen;

import io.moonman.emergingtechnology.content.MachineContent;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Common holders for the polluted ore generation: the biome tag matching the
 * original's hardcoded ocean/beach/river/swampland list, and the single
 * configurable vein feature type (registered into the vanilla feature
 * registry by each platform module; the configured/placed feature datapack
 * JSONs reference it by id).
 */
public final class PollutedWorldgen {

    public static final TagKey<Biome> HAS_POLLUTED_ORES_TAG = TagKey.create(Registries.BIOME,
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "has_polluted_ores"));

    public static final String FEATURE_PATH = "polluted_vein";

    public static final Feature<PollutedVeinConfig> POLLUTED_VEIN = new PollutedVeinFeature(
        PollutedVeinConfig.CODEC.codec());

    private PollutedWorldgen() {
    }
}
