package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/**
 * The growth medium registry for the Hydroponic Grow Bed.
 * In 1.12 media came from JSON loaders too; the 6 base media are static here
 * (values read from the growbed config group, same defaults as the original).
 */
public final class ModMediumProvider {

    public static final int BASE_MEDIUM_COUNT = 6;

    private static @Nullable List<ModMedium> ALL_MEDIA = null;

    public static List<ModMedium> getAllMedia() {
        if (ALL_MEDIA == null) {
            build();
        }
        return ALL_MEDIA;
    }

    private static void build() {
        String[] plants = new String[] {};

        ALL_MEDIA = List.of(
            new ModMedium(1, "minecraft:dirt",
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "dirtFluidUsage"),
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "dirtGrowthModifier"),
                plants, 0, MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "dirtDestroyProbability")),
            new ModMedium(2, "minecraft:sand",
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "sandFluidUsage"),
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "sandGrowthModifier"),
                plants, 0, MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "sandDestroyProbability")),
            new ModMedium(3, "minecraft:gravel",
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "gravelFluidUsage"),
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "gravelGrowthModifier"),
                plants, 0, MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "gravelDestroyProbability")),
            new ModMedium(4, "minecraft:clay",
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "clayFluidUsage"),
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "clayGrowthModifier"),
                plants, 0, MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "clayDestroyProbability")),
            new ModMedium(5, "minecraft:clay_ball",
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "clayFluidUsage"),
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "clayGrowthModifier"),
                plants, 0, MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "clayDestroyProbability")),
            new ModMedium(6, MachineContent.MOD_ID + ":biocharblock",
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "biocharFluidUsage"),
                MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "biocharGrowthModifier"),
                plants, 0, MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "biocharDestroyProbability")));
    }

    public static boolean mediumExists(ItemStack itemStack) {
        return getMediumIdFromItemStack(itemStack) != 0;
    }

    public static @Nullable ModMedium getMediumById(int id) {
        for (ModMedium medium : getAllMedia()) {
            if (id == medium.id) {
                return medium;
            }
        }
        return null;
    }

    public static int getMediumIdFromItemStack(@Nullable ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) {
            return 0;
        }

        String name = BuiltInRegistries.ITEM
            .getKey(itemStack.getItem()).toString();

        for (ModMedium medium : getAllMedia()) {
            if (name.equalsIgnoreCase(medium.name)) {
                return medium.id;
            }
        }

        return 0;
    }

    public static int getGrowthProbabilityForMediumById(int id) {
        ModMedium medium = getMediumById(id);
        return medium == null ? 0 : medium.growthModifier;
    }

    public static int getDestroyProbabilityForMediumById(int id) {
        ModMedium medium = getMediumById(id);
        return medium == null ? 0 : medium.destroyChance;
    }

    public static int getFluidUsageForMediumById(int id) {
        ModMedium medium = getMediumById(id);
        return medium == null ? 0 : medium.waterUsage;
    }

    /**
     * Crop-specific growth boost of a medium (1:1 defaults of the 1.12
     * IdealGrowthBoost* tables), see IdealGrowthBoosts.
     */
    public static int getSpecificPlantGrowthBoostForId(int id, String plantName) {
        return IdealGrowthBoosts.forMedium(id, plantName);
    }

    private ModMediumProvider() {
    }
}
