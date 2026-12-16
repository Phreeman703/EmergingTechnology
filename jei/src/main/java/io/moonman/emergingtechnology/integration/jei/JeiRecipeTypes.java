package io.moonman.emergingtechnology.integration.jei;

import io.moonman.emergingtechnology.content.MachineContent;

import mezz.jei.api.recipe.types.IRecipeType;

public final class JeiRecipeTypes {
    public static final IRecipeType<MachineJeiRecipe> PROCESSOR = create("processor");
    public static final IRecipeType<MachineJeiRecipe> SHREDDER = create("shredder");
    public static final IRecipeType<MachineJeiRecipe> COOKER = create("cooker");
    public static final IRecipeType<MachineJeiRecipe> FABRICATOR = create("fabricator");
    public static final IRecipeType<MachineJeiRecipe> BIOREACTOR = create("bioreactor");
    public static final IRecipeType<MachineJeiRecipe> SCAFFOLDER = create("scaffolder");
    public static final IRecipeType<MachineJeiRecipe> COLLECTOR = create("collector");
    public static final IRecipeType<MachineJeiRecipe> BIOMASS = create("biomass");
    public static final IRecipeType<MachineJeiRecipe> SCRUBBER = create("scrubber");
    public static final IRecipeType<MachineJeiRecipe> ALGAEBIOREACTOR = create("algaebioreactor");
    public static final IRecipeType<MachineJeiRecipe> INJECTOR = create("injector");
    public static final IRecipeType<MachineJeiRecipe> HYDROPONIC = create("hydroponic");
    public static final IRecipeType<MachineJeiRecipe> LIGHT = create("light");
    public static final IRecipeType<MachineJeiRecipe> DIFFUSER = create("diffuser");
    public static final IRecipeType<MachineJeiRecipe> OPTIMISER = create("optimiser");

    private static IRecipeType<MachineJeiRecipe> create(String path) {
        return IRecipeType.create(MachineContent.MOD_ID, path, MachineJeiRecipe.class);
    }

    private JeiRecipeTypes() {
    }
}
