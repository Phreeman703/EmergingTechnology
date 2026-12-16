package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jspecify.annotations.Nullable;

// Processor recipes: shredded materials + organics → blocks, pulp and
// fertilizer. Ported from the stable ProcessorRecipes 1:1 (third-party
// integrations dropped there already; the 1.12 ore dictionary "blockWool"
// became the vanilla wool tag). Lazy build — the wool tag expansion and the
// mod item instances need the registration phase.
public final class ProcessorRecipes {
    private static @Nullable List<MachineRecipe> recipes = null;

    private static List<MachineRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.processorDisabled()) {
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
        // Shredded plastic/starch → Block of Bioplastic
        MachineRecipes.register(recipes, new ItemStack(ContentBlocks.PLASTIC_BLOCK), List.of(
            new ItemStack(ContentItems.SHREDDED_PLASTIC, 4),
            new ItemStack(ContentItems.SHREDDED_STARCH, 4),
            new ItemStack(ContentBlocks.SHREDDED_PLASTIC_BLOCK),
            new ItemStack(ContentBlocks.SHREDDED_STARCH_BLOCK)
        ));

        // Shredded plant → Block of Clear Bioplastic
        MachineRecipes.register(recipes, new ItemStack(ContentBlocks.CLEAR_PLASTIC_BLOCK), List.of(
            new ItemStack(ContentItems.SHREDDED_PLANT, 4),
            new ItemStack(ContentBlocks.SHREDDED_PLANT_BLOCK)
        ));

        // Shredded paper → Paper Pulp
        MachineRecipes.register(recipes, new ItemStack(ContentItems.PAPER_PULP), List.of(
            new ItemStack(ContentItems.SHREDDED_PAPER)
        ));

        // Organics → Fertilizer
        MachineRecipes.register(recipes, new ItemStack(MachineContent.FERTILIZER_ITEM), List.of(
            new ItemStack(ContentItems.ALGAE),
            new ItemStack(Items.EGG),
            new ItemStack(Items.BONE),
            new ItemStack(Items.LEATHER),
            new ItemStack(Items.COD),
            new ItemStack(Items.BONE_MEAL)
        ));

        // Wool → Fertilizer (the old "blockWool" ore dictionary entry)
        BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.WOOL)
            .forEach(holder -> MachineRecipes.register(recipes,
                new ItemStack(MachineContent.FERTILIZER_ITEM), new ItemStack(holder.value())));
        return recipes;
    }

    private ProcessorRecipes() {
    }
}
