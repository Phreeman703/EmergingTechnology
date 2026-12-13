package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Hydroponic Grow Light helpers. Bulb ids (as in the 1.12.2 original):
 * 0 none, 1 red, 2 green, 3 blue, 4 purple (UV), 5 vanilla glowstone.
 */
public final class LightHelper {

    public static final int BULB_NONE = 0;
    public static final int BULB_RED = 1;
    public static final int BULB_GREEN = 2;
    public static final int BULB_BLUE = 3;
    public static final int BULB_PURPLE = 4;
    public static final int BULB_GLOWSTONE = 5;

    public static boolean isGlowstonePowered(ItemStack itemStack) {
        return getBulbTypeIdFromStack(itemStack) == BULB_GLOWSTONE;
    }

    // A disabled light accepts no new bulb; an installed bulb keeps boosting
    // (the placed-machine semantics of the original).
    public static boolean isItemStackValidBulb(ItemStack itemStack) {
        return !MachineConfig.growlightDisabled() && getBulbTypeIdFromStack(itemStack) != BULB_NONE;
    }

    public static int getBulbTypeIdFromStack(ItemStack itemStack) {
        if (itemStack.is(ContentItems.RED_BULB)) {
            return BULB_RED;
        }
        if (itemStack.is(ContentItems.GREEN_BULB)) {
            return BULB_GREEN;
        }
        if (itemStack.is(ContentItems.BLUE_BULB)) {
            return BULB_BLUE;
        }
        if (itemStack.is(ContentItems.PURPLE_BULB)) {
            return BULB_PURPLE;
        }
        if (itemStack.is(Items.GLOWSTONE)) {
            return BULB_GLOWSTONE;
        }
        return BULB_NONE;
    }

    public static int getGrowthProbabilityForBulbById(int id) {
        return switch (id) {
            case BULB_RED -> MachineConfig.growlightGrowthRedBulbModifier();
            case BULB_GREEN -> MachineConfig.growlightGrowthGreenBulbModifier();
            case BULB_BLUE -> MachineConfig.growlightGrowthBlueBulbModifier();
            case BULB_PURPLE -> MachineConfig.growlightGrowthPurpleBulbModifier();
            default -> 0;
        };
    }

    /**
     * Simple colour enum for the blockstate BULBTYPE property.
     */
    public enum BulbTypeEnum {
        INVALID,
        RED,
        GREEN,
        BLUE,
        UV;

        public static BulbTypeEnum getById(int id) {
            return BulbTypeEnum.values()[id];
        }
    }

    public static BulbTypeEnum getBulbTypeEnumFromId(int id) {
        if (id < 0 || id > 4) {
            return BulbTypeEnum.INVALID;
        }
        return BulbTypeEnum.getById(id);
    }

    /**
     * The BULBTYPE blockstate stores the bulb colour (0-4).
     */
    public static int getBulbColourFromBulbId(int id) {
        return switch (id) {
            case BULB_RED, BULB_GREEN, BULB_BLUE, BULB_PURPLE -> id;
            default -> 0;
        };
    }

    public static int getEnergyUsageModifierForBulbById(int id) {
        return switch (id) {
            case BULB_RED -> MachineConfig.growlightEnergyRedBulbModifier();
            case BULB_GREEN -> MachineConfig.growlightEnergyGreenBulbModifier();
            case BULB_BLUE -> MachineConfig.growlightEnergyBlueBulbModifier();
            case BULB_PURPLE -> MachineConfig.growlightEnergyPurpleBulbModifier();
            default -> 1;
        };
    }

    private LightHelper() {
    }
}
