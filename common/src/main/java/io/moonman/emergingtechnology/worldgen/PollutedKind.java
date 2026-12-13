package io.moonman.emergingtechnology.worldgen;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.content.ContentBlocks;

import java.util.Locale;
import java.util.function.Supplier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The three polluted terrain veins. Each kind carries its original config
 * keys, the vanilla block its veins replace (the original replaced only the
 * exact target block) and the polluted block it places. Blocks are read
 * through suppliers at placement time — the registry holds them only after
 * the content suppliers ran.
 */
public enum PollutedKind {
    SAND(AdapterConfigSchema.PARAM_GENERATE_SAND, AdapterConfigSchema.PARAM_SAND_BIOME_RESTRICTION,
        AdapterConfigSchema.PARAM_SAND_MIN_VEIN_SIZE, AdapterConfigSchema.PARAM_SAND_MAX_VEIN_SIZE,
        AdapterConfigSchema.PARAM_SAND_CHANCES_TO_SPAWN, AdapterConfigSchema.PARAM_SAND_MIN_Y,
        AdapterConfigSchema.PARAM_SAND_MAX_Y,
        () -> ContentBlocks.POLLUTED_SAND, () -> Blocks.SAND),
    DIRT(AdapterConfigSchema.PARAM_GENERATE_DIRT, AdapterConfigSchema.PARAM_DIRT_BIOME_RESTRICTION,
        AdapterConfigSchema.PARAM_DIRT_MIN_VEIN_SIZE, AdapterConfigSchema.PARAM_DIRT_MAX_VEIN_SIZE,
        AdapterConfigSchema.PARAM_DIRT_CHANCES_TO_SPAWN, AdapterConfigSchema.PARAM_DIRT_MIN_Y,
        AdapterConfigSchema.PARAM_DIRT_MAX_Y,
        () -> ContentBlocks.POLLUTED_DIRT, () -> Blocks.DIRT),
    GRAVEL(AdapterConfigSchema.PARAM_GENERATE_GRAVEL, AdapterConfigSchema.PARAM_GRAVEL_BIOME_RESTRICTION,
        AdapterConfigSchema.PARAM_GRAVEL_MIN_VEIN_SIZE, AdapterConfigSchema.PARAM_GRAVEL_MAX_VEIN_SIZE,
        AdapterConfigSchema.PARAM_GRAVEL_CHANCES_TO_SPAWN, AdapterConfigSchema.PARAM_GRAVEL_MIN_Y,
        AdapterConfigSchema.PARAM_GRAVEL_MAX_Y,
        () -> ContentBlocks.POLLUTED_GRAVEL, () -> Blocks.GRAVEL);

    private final String generateKey;
    private final String biomeRestrictionKey;
    private final String minVeinSizeKey;
    private final String maxVeinSizeKey;
    private final String chancesKey;
    private final String minYKey;
    private final String maxYKey;
    private final Supplier<Block> pollutedBlock;
    private final Supplier<Block> targetBlock;

    PollutedKind(String generateKey, String biomeRestrictionKey, String minVeinSizeKey, String maxVeinSizeKey,
        String chancesKey, String minYKey, String maxYKey, Supplier<Block> pollutedBlock, Supplier<Block> targetBlock) {
        this.generateKey = generateKey;
        this.biomeRestrictionKey = biomeRestrictionKey;
        this.minVeinSizeKey = minVeinSizeKey;
        this.maxVeinSizeKey = maxVeinSizeKey;
        this.chancesKey = chancesKey;
        this.minYKey = minYKey;
        this.maxYKey = maxYKey;
        this.pollutedBlock = pollutedBlock;
        this.targetBlock = targetBlock;
    }

    public String generateKey() {
        return generateKey;
    }

    public String biomeRestrictionKey() {
        return biomeRestrictionKey;
    }

    public String minVeinSizeKey() {
        return minVeinSizeKey;
    }

    public String maxVeinSizeKey() {
        return maxVeinSizeKey;
    }

    public String chancesKey() {
        return chancesKey;
    }

    public String minYKey() {
        return minYKey;
    }

    public String maxYKey() {
        return maxYKey;
    }

    public Block pollutedBlock() {
        return pollutedBlock.get();
    }

    public Block targetBlock() {
        return targetBlock.get();
    }

    // Lowercase name used by the configured-feature datapack JSONs.
    public String configName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PollutedKind byName(String name) {
        return valueOf(name.toUpperCase(Locale.ROOT));
    }
}
