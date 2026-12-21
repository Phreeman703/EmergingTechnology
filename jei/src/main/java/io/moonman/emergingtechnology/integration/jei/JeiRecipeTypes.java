package io.moonman.emergingtechnology.integration.jei;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipe;

import mezz.jei.api.recipe.types.IRecipeType;

public final class JeiRecipeTypes {
    public static final IRecipeType<MachineDisplayRecipe> PROCESSOR = create("processor");
    public static final IRecipeType<MachineDisplayRecipe> SHREDDER = create("shredder");
    public static final IRecipeType<MachineDisplayRecipe> COOKER = create("cooker");
    public static final IRecipeType<MachineDisplayRecipe> FABRICATOR = create("fabricator");
    public static final IRecipeType<MachineDisplayRecipe> BIOREACTOR = create("bioreactor");
    public static final IRecipeType<MachineDisplayRecipe> SCAFFOLDER = create("scaffolder");
    public static final IRecipeType<MachineDisplayRecipe> COLLECTOR = create("collector");
    public static final IRecipeType<MachineDisplayRecipe> BIOMASS = create("biomass");
    public static final IRecipeType<MachineDisplayRecipe> SCRUBBER = create("scrubber");
    public static final IRecipeType<MachineDisplayRecipe> ALGAEBIOREACTOR = create("algaebioreactor");
    public static final IRecipeType<MachineDisplayRecipe> INJECTOR = create("injector");
    public static final IRecipeType<MachineDisplayRecipe> HYDROPONIC = create("hydroponic");
    public static final IRecipeType<MachineDisplayRecipe> LIGHT = create("light");
    public static final IRecipeType<MachineDisplayRecipe> DIFFUSER = create("diffuser");
    public static final IRecipeType<MachineDisplayRecipe> OPTIMISER = create("optimiser");

    private static IRecipeType<MachineDisplayRecipe> create(String path) {
        return IRecipeType.create(MachineContent.MOD_ID, path, MachineDisplayRecipe.class);
    }

    private JeiRecipeTypes() {
    }
}
