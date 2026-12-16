package io.moonman.emergingtechnology.integration.jei;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record MachineJeiRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
    List<FluidJeiIngredient> fluidInputs, List<FluidJeiIngredient> fluidOutputs, List<Component> details,
    List<Component> energyDetails, List<Identifier> sourceRecipeIds) {
    public MachineJeiRecipe {
        inputs = immutableStacks(inputs);
        outputs = immutableStacks(outputs);
        fluidInputs = List.copyOf(fluidInputs);
        fluidOutputs = List.copyOf(fluidOutputs);
        details = List.copyOf(details);
        energyDetails = List.copyOf(energyDetails);
        sourceRecipeIds = List.copyOf(sourceRecipeIds);
    }

    public MachineJeiRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
        List<FluidJeiIngredient> fluidInputs, List<FluidJeiIngredient> fluidOutputs, List<Component> details,
        List<Identifier> sourceRecipeIds) {
        this(identifier, inputs, outputs, fluidInputs, fluidOutputs, details, List.of(), sourceRecipeIds);
    }

    public MachineJeiRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
        List<FluidJeiIngredient> fluidInputs, List<FluidJeiIngredient> fluidOutputs, List<Component> details) {
        this(identifier, inputs, outputs, fluidInputs, fluidOutputs, details, List.of(), List.of());
    }

    public MachineJeiRecipe(Identifier identifier, List<ItemStack> inputs, List<ItemStack> outputs,
        List<FluidJeiIngredient> fluidInputs, List<FluidJeiIngredient> fluidOutputs, List<Component> details,
        Component energy) {
        this(identifier, inputs, outputs, fluidInputs, fluidOutputs, details, List.of(energy), List.of());
    }

    private static List<ItemStack> immutableStacks(List<ItemStack> stacks) {
        return stacks.stream().map(ItemStack::copy).toList();
    }
}
