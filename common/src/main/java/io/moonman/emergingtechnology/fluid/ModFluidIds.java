package io.moonman.emergingtechnology.fluid;

import io.moonman.emergingtechnology.content.MachineContent;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

/**
 * Fluid identifiers and registry-path strings, parsed once here. The path
 * strings exist for the legacy save format: the stable forge tanks wrote
 * bare registry paths ("water", "carbondioxide") into FluidName instead of
 * full identifiers, so machines keep matching and writing those exact
 * strings for old saves.
 */
public final class ModFluidIds {
    public static final Identifier WATER = Identifier.parse("minecraft:water");
    public static final Identifier LAVA = Identifier.parse("minecraft:lava");
    public static final Identifier CARBON_DIOXIDE =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "carbondioxide");
    public static final Identifier NUTRIENT =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "nutrient");

    public static final String WATER_PATH = "water";
    public static final String LAVA_PATH = "lava";
    public static final String CARBON_DIOXIDE_PATH = "carbondioxide";
    public static final String NUTRIENT_PATH = "nutrient";

    public static final TagKey<Fluid> WATER_TAG = TagKey.create(Registries.FLUID,
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, WATER_PATH));

    private ModFluidIds() {
    }
}
