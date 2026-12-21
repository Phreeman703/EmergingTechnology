package io.moonman.emergingtechnology.integration.rei;

import io.moonman.emergingtechnology.content.MachineContent;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;

public final class ReiRecipeTypes {
    public static final CategoryIdentifier<MachineReiDisplay> PROCESSOR = create("processor");
    public static final CategoryIdentifier<MachineReiDisplay> SHREDDER = create("shredder");
    public static final CategoryIdentifier<MachineReiDisplay> COOKER = create("cooker");
    public static final CategoryIdentifier<MachineReiDisplay> FABRICATOR = create("fabricator");
    public static final CategoryIdentifier<MachineReiDisplay> BIOREACTOR = create("bioreactor");
    public static final CategoryIdentifier<MachineReiDisplay> SCAFFOLDER = create("scaffolder");
    public static final CategoryIdentifier<MachineReiDisplay> COLLECTOR = create("collector");
    public static final CategoryIdentifier<MachineReiDisplay> BIOMASS = create("biomass");
    public static final CategoryIdentifier<MachineReiDisplay> SCRUBBER = create("scrubber");
    public static final CategoryIdentifier<MachineReiDisplay> ALGAEBIOREACTOR = create("algaebioreactor");
    public static final CategoryIdentifier<MachineReiDisplay> INJECTOR = create("injector");
    public static final CategoryIdentifier<MachineReiDisplay> HYDROPONIC = create("hydroponic");
    public static final CategoryIdentifier<MachineReiDisplay> LIGHT = create("light");
    public static final CategoryIdentifier<MachineReiDisplay> DIFFUSER = create("diffuser");
    public static final CategoryIdentifier<MachineReiDisplay> OPTIMISER = create("optimiser");

    private static CategoryIdentifier<MachineReiDisplay> create(String path) {
        return CategoryIdentifier.of(MachineContent.MOD_ID, path);
    }

    private ReiRecipeTypes() {
    }
}
