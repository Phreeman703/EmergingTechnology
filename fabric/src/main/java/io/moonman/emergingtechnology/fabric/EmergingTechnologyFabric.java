package io.moonman.emergingtechnology.fabric;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.worldgen.PollutedWorldgen;

import com.mojang.logging.LogUtils;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
public final class EmergingTechnologyFabric implements ModInitializer {
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        // Config before registration: values must be readable during
        // content registration.
        FabricConfigAdapter.load(FabricLoader.getInstance()
            .getConfigDir().resolve("emergingtechnology-adapter.json"));
        FabricPlatform.init();
        FabricPlatform.registerFuelValues();
        FabricAdapterGameTests.registerTestFunctions();
        FabricMachineGameTests.registerTestFunctions();
        FabricGeneratorGameTests.registerTestFunctions();
        registerPollutedOres();
        LOGGER.info("[ET] loader=fabric adapter layer initialized");
    }

    // Fabric has no biome-modifier JSON registry — the polluted ores are
    // wired in code. The veins run in EVERY overworld biome (like the
    // Forge/NeoForge biome modifiers); the feature itself applies the
    // per-kind biome restriction from the config at placement time. The
    // placed features come from the common datapack JSONs
    // (worldgen/placed_feature); Forge and NeoForge wire the same features
    // through their biome-modifier JSONs.
    // Biome membership is tag-based (the same selector the Forge/NeoForge
    // biome modifiers use), so it does not depend on the world generator —
    // the flat gametest world would never match a dimension-based selector.
    private static final TagKey<Biome> OVERWORLD_BIOMES =
        TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_overworld"));

    private static void registerPollutedOres() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, PollutedWorldgen.FEATURE_PATH),
            PollutedWorldgen.POLLUTED_VEIN);
        BiomeModifications.addFeature(
            BiomeSelectors.tag(OVERWORLD_BIOMES),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "polluted_dirt_placed")));
        BiomeModifications.addFeature(
            BiomeSelectors.tag(OVERWORLD_BIOMES),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "polluted_sand_placed")));
        BiomeModifications.addFeature(
            BiomeSelectors.tag(OVERWORLD_BIOMES),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "polluted_gravel_placed")));
    }
}
