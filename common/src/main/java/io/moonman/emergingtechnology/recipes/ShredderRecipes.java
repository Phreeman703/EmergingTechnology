package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jspecify.annotations.Nullable;

// Shredder recipes: plants/plastic/starch/paper → shredded materials.
// Ported from the stable ShredderRecipes 1:1 (third-party integrations
// dropped there already). Lazy build — mod item instances exist only after
// the platform registration suppliers ran ContentItems.create().
public final class ShredderRecipes {
    private static @Nullable List<MachineRecipe> recipes = null;

    private static List<MachineRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.shredderDisabled()) {
            return List.of();
        }
        if (recipes == null) {
            recipes = build();
        }
        return recipes;
    }

    public static List<MachineRecipe> getRecipes() {
        return MachineRecipes.copyRecipes(recipes());
    }

    public static MachineRecipe find(ItemStack stack) {
        return MachineRecipes.find(stack, recipes());
    }

    public static ItemStack getOutputByItemStack(ItemStack stack) {
        return MachineRecipes.getOutputByItemStack(stack, recipes());
    }

    public static boolean isValidInput(ItemStack stack) {
        return find(stack) != null;
    }

    private static List<MachineRecipe> build() {
        List<MachineRecipe> recipes = new ArrayList<>();
        // Plants → Shredded Plant
        MachineRecipes.register(recipes, new ItemStack(ContentItems.SHREDDED_PLANT), List.of(
            new ItemStack(Items.SUGAR_CANE),
            new ItemStack(ContentItems.ALGAE)
        ));

        // Plastic items → Shredded Plastic
        MachineRecipes.register(recipes, new ItemStack(ContentItems.SHREDDED_PLASTIC), List.of(
            new ItemStack(ContentBlocks.FRAME),
            new ItemStack(ContentItems.PLASTIC_SHEET),
            new ItemStack(ContentItems.PLASTIC_ROD),
            new ItemStack(ContentItems.PLASTIC_TISSUE_SCAFFOLD),
            new ItemStack(ContentItems.BLUE_BULB),
            new ItemStack(ContentItems.GREEN_BULB),
            new ItemStack(ContentItems.PURPLE_BULB),
            new ItemStack(ContentItems.RED_BULB),
            new ItemStack(ContentItems.PLASTIC_WASTE),
            new ItemStack(ContentItems.PLASTIC_BOTTLE),
            new ItemStack(ContentItems.TURBINE)
        ));

        // Starch items → Shredded Starch
        MachineRecipes.register(recipes, new ItemStack(ContentItems.SHREDDED_STARCH), List.of(
            new ItemStack(Items.BEETROOT),
            new ItemStack(Items.POTATO),
            new ItemStack(Items.POISONOUS_POTATO)
        ));

        // Paper → Shredded Paper
        MachineRecipes.register(recipes, new ItemStack(ContentItems.SHREDDED_PAPER), List.of(
            new ItemStack(Items.PAPER),
            new ItemStack(ContentItems.PAPER_WASTE)
        ));

        // Book → Shredded Paper x3
        MachineRecipes.register(recipes, new ItemStack(ContentItems.SHREDDED_PAPER, 3), List.of(
            new ItemStack(Items.BOOK)
        ));
        return recipes;
    }

    private ShredderRecipes() {
    }
}
