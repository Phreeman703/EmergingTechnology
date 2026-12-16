package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

// Biomass → Biochar recipes for the Biomass Generator.
// The input/output items live in MachineContent (platform-registered).
public final class BiomassRecipes {
    private static @Nullable List<MachineRecipe> recipes = null;

    private static List<MachineRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.biomassDisabled()) {
            return List.of();
        }
        if (recipes == null) {
            recipes = List.of(new MachineRecipe(
                new ItemStack(MachineContent.BIOCHAR_ITEM),
                new ItemStack(MachineContent.BIOMASS_ITEM)));
        }
        return recipes;
    }

    public static List<MachineRecipe> getRecipes() {
        return MachineRecipes.copyRecipes(recipes());
    }

    public static ItemStack getPlannedStackById(String itemId) {
        return BuiltInRegistries.ITEM.get(Identifier.parse(itemId))
            .map(reference -> getOutputByItemStack(new ItemStack(reference.value())))
            .orElse(ItemStack.EMPTY);
    }

    public static ItemStack getOutputByItemStack(ItemStack stack) {
        return MachineRecipes.getOutputByItemStack(stack, recipes());
    }

    public static boolean isValidInput(ItemStack stack) {
        return MachineRecipes.isValidInput(stack, recipes());
    }

    private BiomassRecipes() {
    }
}
