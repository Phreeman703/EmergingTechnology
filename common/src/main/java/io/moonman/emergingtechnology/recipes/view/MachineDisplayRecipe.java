package io.moonman.emergingtechnology.recipes.view;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record MachineDisplayRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
    List<FluidDisplayIngredient> fluidInputs, List<FluidDisplayIngredient> fluidOutputs, List<Component> details,
    List<Component> energyDetails, List<Identifier> sourceRecipeIds) {
    public MachineDisplayRecipe {
        inputs = immutableStacks(inputs);
        outputs = immutableStacks(outputs);
        fluidInputs = List.copyOf(fluidInputs);
        fluidOutputs = List.copyOf(fluidOutputs);
        details = List.copyOf(details);
        energyDetails = List.copyOf(energyDetails);
        sourceRecipeIds = List.copyOf(sourceRecipeIds);
    }

    public MachineDisplayRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
        List<FluidDisplayIngredient> fluidInputs, List<FluidDisplayIngredient> fluidOutputs, List<Component> details,
        List<Identifier> sourceRecipeIds) {
        this(identifier, inputs, outputs, fluidInputs, fluidOutputs, details, List.of(), sourceRecipeIds);
    }

    public MachineDisplayRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
        List<FluidDisplayIngredient> fluidInputs, List<FluidDisplayIngredient> fluidOutputs, List<Component> details) {
        this(identifier, inputs, outputs, fluidInputs, fluidOutputs, details, List.of(), List.of());
    }

    public MachineDisplayRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
        List<FluidDisplayIngredient> fluidInputs, List<FluidDisplayIngredient> fluidOutputs, List<Component> details,
        Component energy) {
        this(identifier, inputs, outputs, fluidInputs, fluidOutputs, details, List.of(energy), List.of());
    }

    private static List<ItemStack> immutableStacks(List<ItemStack> stacks) {
        return stacks.stream().map(ItemStack::copy).toList();
    }
}
