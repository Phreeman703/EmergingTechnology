package io.moonman.emergingtechnology.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Config of the configurable polluted-vein feature: the configured-feature
 * datapack JSONs differ only in the vein kind; every other value (vein size,
 * attempts per chunk, Y range, biome restriction, generate flags) is read
 * from the loaded machine config at placement time.
 */
public record PollutedVeinConfig(PollutedKind kind) implements FeatureConfiguration {

    public static final MapCodec<PollutedVeinConfig> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(Codec.STRING.fieldOf("kind").forGetter(PollutedVeinConfig::name))
        .apply(instance, PollutedVeinConfig::byName));

    private String name() {
        return kind.configName();
    }

    private static PollutedVeinConfig byName(String name) {
        return new PollutedVeinConfig(PollutedKind.byName(name));
    }
}
