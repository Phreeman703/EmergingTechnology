package io.moonman.emergingtechnology.recipes.view;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.DiffuserHelper;
import io.moonman.emergingtechnology.helpers.machines.LightHelper;
import io.moonman.emergingtechnology.helpers.machines.ModMedium;
import io.moonman.emergingtechnology.helpers.machines.ModMediumProvider;
import io.moonman.emergingtechnology.recipes.AlgaeBioreactorRecipes;
import io.moonman.emergingtechnology.recipes.BiomassRecipes;
import io.moonman.emergingtechnology.recipes.BioreactorRecipes;
import io.moonman.emergingtechnology.recipes.CollectorRecipes;
import io.moonman.emergingtechnology.recipes.CookerRecipes;
import io.moonman.emergingtechnology.recipes.FabricatorRecipes;
import io.moonman.emergingtechnology.recipes.InjectorRecipes;
import io.moonman.emergingtechnology.recipes.MachineRecipe;
import io.moonman.emergingtechnology.recipes.OptimiserRecipes;
import io.moonman.emergingtechnology.recipes.ProcessorRecipes;
import io.moonman.emergingtechnology.recipes.RecipeInputs;
import io.moonman.emergingtechnology.recipes.ScaffolderRecipes;
import io.moonman.emergingtechnology.recipes.ShredderRecipes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

public final class MachineDisplayRecipeFactory {
    private static final String KEY_ENERGY = "jei.emergingtechnology.energy";
    private static final String KEY_ENERGY_GENERATED = "jei.emergingtechnology.energy_generated";
    private static final String KEY_PROGRAM = "jei.emergingtechnology.program";
    private static final String KEY_FILAMENT = "jei.emergingtechnology.filament";
    private static final String KEY_CORES = "jei.emergingtechnology.cores";
    private static final String KEY_TARGETS = "jei.emergingtechnology.targets";
    private static final String KEY_GROWTH = "jei.emergingtechnology.growth";
    private static final String KEY_ENERGY_MULTIPLIER = "jei.emergingtechnology.energy_multiplier";
    private static final String KEY_DESTROY = "jei.emergingtechnology.destroy";
    private static final String KEY_BOOST = "jei.emergingtechnology.boost";
    private static final String KEY_RANGE = "jei.emergingtechnology.range";
    private static final String KEY_RANDOM = "jei.emergingtechnology.random_output";

    public static List<MachineDisplayRecipe> processor() {
        return machine("processor", ProcessorRecipes.getRecipes(),
            FluidDisplayIngredient.list(ModFluidIds.WATER, MachineConfig.processorWaterBaseUsage()), List.of(),
            List.of(), List.of(Component.translatable(KEY_ENERGY, MachineConfig.processorEnergyBaseUsage())));
    }

    public static List<MachineDisplayRecipe> shredder() {
        return machine("shredder", ShredderRecipes.getRecipes(), List.of(), List.of(),
            List.of(), List.of(Component.translatable(KEY_ENERGY, MachineConfig.shredderEnergyBaseUsage())));
    }

    public static List<MachineDisplayRecipe> cooker() {
        return machine("cooker", CookerRecipes.getSyntheticRecipes(), List.of(), List.of(), List.of());
    }

    public static List<MachineDisplayRecipe> fabricator() {
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        var recipes = FabricatorRecipes.getRecipes();
        for (int i = 0; i < recipes.size(); i++) {
            var recipe = recipes.get(i);
            displays.add(new MachineDisplayRecipe(id("fabricator", i), List.of(recipe.getInput()), List.of(recipe.getOutput()),
                List.of(), List.of(), List.of(Component.translatable(KEY_PROGRAM, recipe.id).append(" · ")
                    .append(Component.translatable(KEY_FILAMENT, recipe.cost))),
                Component.translatable(KEY_ENERGY, MachineConfig.fabricatorEnergyBaseUsage())));
        }
        return displays;
    }

    public static List<MachineDisplayRecipe> bioreactor() {
        return machine("bioreactor", BioreactorRecipes.getRecipes(),
            FluidDisplayIngredient.list(ModFluidIds.WATER, MachineConfig.bioreactorWaterUsage()), List.of(),
            List.of(), List.of(Component.translatable(KEY_ENERGY, MachineConfig.bioreactorEnergyUsage())));
    }

    public static List<MachineDisplayRecipe> scaffolder() {
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        var recipes = ScaffolderRecipes.recipes();
        for (int i = 0; i < recipes.size(); i++) {
            MachineRecipe recipe = recipes.get(i);
            displays.add(new MachineDisplayRecipe(id("scaffolder", i),
                List.of(recipe.getInput(), new ItemStack(ContentItems.PLASTIC_TISSUE_SCAFFOLD)),
                List.of(recipe.getOutput()), List.of(), List.of(), List.of(),
                Component.translatable(KEY_ENERGY, MachineConfig.scaffolderEnergyUsage())));
        }
        return displays;
    }

    public static List<MachineDisplayRecipe> collector() {
        return machine("collector", CollectorRecipes.getRecipes(), List.of(), List.of(),
            List.of(Component.translatable(KEY_RANDOM)));
    }

    public static List<MachineDisplayRecipe> biomass() {
        return machine("biomass", BiomassRecipes.getRecipes(), List.of(), List.of(),
            List.of(), List.of(Component.translatable(KEY_ENERGY_GENERATED, MachineConfig.biomassEnergyGenerated())));
    }

    public static List<MachineDisplayRecipe> scrubber() {
        if (MachineConfig.scrubberDisabled()) {
            return List.of();
        }
        int baseGas = MachineConfig.scrubberGasGenerated();
        List<Component> energyDetails = List.of(Component.translatable(KEY_ENERGY, MachineConfig.scrubberEnergyBaseUsage()));
        return List.of(
            new MachineDisplayRecipe(id("scrubber", 0), List.of(), List.of(),
                FluidDisplayIngredient.list(ModFluidIds.WATER, MachineConfig.scrubberWaterBaseUsage()),
                FluidDisplayIngredient.list(ModFluidIds.CARBON_DIOXIDE, baseGas), List.of(), energyDetails, List.of()),
            new MachineDisplayRecipe(id("scrubber", 1), List.of(new ItemStack(MachineContent.BIOCHAR_ITEM)), List.of(),
                FluidDisplayIngredient.list(ModFluidIds.WATER, MachineConfig.scrubberWaterBaseUsage()),
                FluidDisplayIngredient.list(ModFluidIds.CARBON_DIOXIDE, baseGas + MachineConfig.biocharBoostAmount()),
                List.of(), energyDetails, List.of()));
    }

    public static List<MachineDisplayRecipe> algaeBioreactor() {
        return machine("algaebioreactor", AlgaeBioreactorRecipes.getRecipes(),
            List.of(FluidDisplayIngredient.of(ModFluidIds.WATER, MachineConfig.algaeBioreactorWaterUsage()),
                FluidDisplayIngredient.of(ModFluidIds.CARBON_DIOXIDE, MachineConfig.algaeBioreactorGasUsage())),
            List.of(), List.of(), List.of(Component.translatable(KEY_ENERGY, MachineConfig.algaeBioreactorEnergyUsage())));
    }

    public static List<MachineDisplayRecipe> injector() {
        return machine("injector", InjectorRecipes.getRecipes(),
            FluidDisplayIngredient.list(ModFluidIds.WATER, MachineConfig.injectorWaterBaseUsage()),
            FluidDisplayIngredient.list(ModFluidIds.NUTRIENT, MachineConfig.injectorFluidGenerated()),
            List.of(), List.of(Component.translatable(KEY_ENERGY, MachineConfig.injectorEnergyBaseUsage())));
    }

    public static List<MachineDisplayRecipe> hydroponic() {
        if (MachineConfig.growBedDisabled()) {
            return List.of();
        }
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        for (ModMedium medium : ModMediumProvider.getAllMedia()) {
            ItemStack input = BuiltInRegistries.ITEM.get(Identifier.parse(medium.name))
                .map(reference -> new ItemStack(reference.value())).orElse(ItemStack.EMPTY);
            if (input.isEmpty()) {
                continue;
            }
            displays.add(new MachineDisplayRecipe(id("hydroponic", medium.id), List.of(input), List.of(),
                FluidDisplayIngredient.list(ModFluidIds.WATER, medium.waterUsage), List.of(),
                List.of(Component.translatable(KEY_GROWTH, medium.growthModifier),
                    Component.translatable(KEY_DESTROY, medium.destroyChance))));
        }
        return displays;
    }

    public static List<MachineDisplayRecipe> light() {
        if (MachineConfig.growlightDisabled()) {
            return List.of();
        }
        List<ItemStack> bulbs = List.of(new ItemStack(ContentItems.RED_BULB), new ItemStack(ContentItems.GREEN_BULB),
            new ItemStack(ContentItems.BLUE_BULB), new ItemStack(ContentItems.PURPLE_BULB), new ItemStack(Items.GLOWSTONE));
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        for (int i = 0; i < bulbs.size(); i++) {
            int bulbId = LightHelper.getBulbTypeIdFromStack(bulbs.get(i));
            displays.add(new MachineDisplayRecipe(id("light", bulbId), List.of(bulbs.get(i)), List.of(), List.of(), List.of(),
                List.of(Component.translatable(KEY_GROWTH, LightHelper.getGrowthProbabilityForBulbById(bulbId)),
                    Component.translatable(KEY_ENERGY_MULTIPLIER, LightHelper.getEnergyUsageModifierForBulbById(bulbId)))));
        }
        return displays;
    }

    public static List<MachineDisplayRecipe> diffuser() {
        if (MachineConfig.diffuserDisabled()) {
            return List.of();
        }
        List<ItemStack> nozzles = List.of(new ItemStack(ContentItems.NOZZLE_PRECISE),
            new ItemStack(ContentItems.NOZZLE_LONG), new ItemStack(ContentItems.NOZZLE_SMART));
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        for (ItemStack nozzle : nozzles) {
            int nozzleId = DiffuserHelper.getNozzleIdForItemStack(nozzle);
            displays.add(new MachineDisplayRecipe(id("diffuser", nozzleId), List.of(nozzle), List.of(),
                FluidDisplayIngredient.list(ModFluidIds.CARBON_DIOXIDE, MachineConfig.diffuserGasBaseUsage()), List.of(),
                List.of(Component.translatable(KEY_BOOST, DiffuserHelper.getNozzleBoostModifierById(nozzleId)).append(" · ")
                    .append(Component.translatable(KEY_RANGE, DiffuserHelper.getNozzleRangeModifierById(nozzleId)))),
                Component.translatable(KEY_ENERGY, MachineConfig.diffuserEnergyBaseUsage())));
        }
        return displays;
    }

    public static List<MachineDisplayRecipe> optimiser() {
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        var recipes = OptimiserRecipes.getRecipes();
        for (int i = 0; i < recipes.size(); i++) {
            var recipe = recipes.get(i);
            displays.add(new MachineDisplayRecipe(id("optimiser", i), List.of(recipe.getInput()), List.of(),
                FluidDisplayIngredient.list(ModFluidIds.WATER, MachineConfig.optimiserWaterUsage()), List.of(),
                List.of(Component.translatable(KEY_CORES, recipe.getCores()).append(" · ")
                    .append(Component.translatable(KEY_TARGETS))),
                Component.translatable(KEY_ENERGY, MachineConfig.optimiserEnergyUsage())));
        }
        return displays;
    }

    public static boolean isSmeltingDisplay(FurnaceRecipeDisplay display) {
        ContextMap context = ContextMap.builder().buildAndValidate(SlotDisplayContext.CONTEXT);
        return display.craftingStation().resolveForStacks(context).stream().anyMatch(stack -> stack.is(Items.FURNACE));
    }

    public static List<MachineDisplayRecipe> cookerSmelting(RecipeHolder<?> holder, ContextMap context) {
        if (MachineConfig.cookerDisabled() || !(holder.value() instanceof SmeltingRecipe recipe)) {
            return List.of();
        }
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        List<ItemStack> inputs = RecipeInputs.resolveDisplay(recipe.input(), context).stream()
            .filter(input -> !input.isEmpty() && input.has(DataComponents.CONSUMABLE)).toList();
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack input = inputs.get(i);
            ItemStack output = recipe.assemble(new SingleRecipeInput(input));
            if (output.isEmpty()) {
                continue;
            }
            Identifier source = holder.id().identifier();
            Identifier displayId = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID,
                "/cooker/smelting/" + source.getNamespace() + "/" + source.getPath() + "/" + i);
            displays.add(new MachineDisplayRecipe(displayId, List.of(input), List.of(output), List.of(), List.of(), List.of(),
                List.of(source)));
        }
        return displays;
    }

    private static List<MachineDisplayRecipe> machine(String category, List<MachineRecipe> recipes,
        List<FluidDisplayIngredient> fluidInputs, List<FluidDisplayIngredient> fluidOutputs, List<Component> details) {
        return machine(category, recipes, fluidInputs, fluidOutputs, details, List.of());
    }

    private static List<MachineDisplayRecipe> machine(String category, List<MachineRecipe> recipes,
        List<FluidDisplayIngredient> fluidInputs, List<FluidDisplayIngredient> fluidOutputs, List<Component> details,
        List<Component> energyDetails) {
        List<MachineDisplayRecipe> displays = new ArrayList<>();
        for (int i = 0; i < recipes.size(); i++) {
            MachineRecipe recipe = recipes.get(i);
            List<ItemStack> inputs = recipe.getInput().isEmpty() ? List.of() : List.of(recipe.getInput().copy());
            List<ItemStack> outputs = recipe.getOutput().isEmpty() ? List.of() : List.of(recipe.getOutput().copy());
            displays.add(new MachineDisplayRecipe(id(category, i), inputs, outputs, fluidInputs, fluidOutputs, details,
                energyDetails, List.of()));
        }
        return displays;
    }

    private static Identifier id(String category, int index) {
        return Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "/" + category + "/" + index);
    }

    private MachineDisplayRecipeFactory() {
    }
}
