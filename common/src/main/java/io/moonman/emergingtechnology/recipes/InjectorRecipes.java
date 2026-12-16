package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import org.jspecify.annotations.Nullable;

// Nutrient Injector: Fertilizer → Dirt byproduct (+ nutrient fluid in the
// machine's tank).
public final class InjectorRecipes {
    private static @Nullable List<MachineRecipe> recipes = null;

    private static List<MachineRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.injectorDisabled()) {
            return List.of();
        }
        if (recipes == null) {
            recipes = List.of(new MachineRecipe(
                new ItemStack(Blocks.DIRT),
                new ItemStack(MachineContent.FERTILIZER_ITEM)));
        }
        return recipes;
    }

    public static List<MachineRecipe> getRecipes() {
        return MachineRecipes.copyRecipes(recipes());
    }

    public static ItemStack getOutputByItemStack(ItemStack stack) {
        return MachineRecipes.getOutputByItemStack(stack, recipes());
    }

    public static boolean isValidInput(ItemStack stack) {
        return MachineRecipes.isValidInput(stack, recipes());
    }

    private InjectorRecipes() {
    }
}
