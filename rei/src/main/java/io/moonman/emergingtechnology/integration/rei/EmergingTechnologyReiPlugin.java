package io.moonman.emergingtechnology.integration.rei;

import io.moonman.emergingtechnology.client.AlgaeBioreactorScreen;
import io.moonman.emergingtechnology.client.BiomassGeneratorScreen;
import io.moonman.emergingtechnology.client.BioreactorScreen;
import io.moonman.emergingtechnology.client.CollectorScreen;
import io.moonman.emergingtechnology.client.CookerScreen;
import io.moonman.emergingtechnology.client.DiffuserScreen;
import io.moonman.emergingtechnology.client.FabricatorScreen;
import io.moonman.emergingtechnology.client.HydroponicScreen;
import io.moonman.emergingtechnology.client.InjectorScreen;
import io.moonman.emergingtechnology.client.LightScreen;
import io.moonman.emergingtechnology.client.OptimiserScreen;
import io.moonman.emergingtechnology.client.ProcessorScreen;
import io.moonman.emergingtechnology.client.ScaffolderScreen;
import io.moonman.emergingtechnology.client.ScrubberScreen;
import io.moonman.emergingtechnology.client.ShredderScreen;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipe;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipeFactory;

import java.util.List;

import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;

public class EmergingTechnologyReiPlugin implements REIClientPlugin {
    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new MachineReiCategory(ReiRecipeTypes.PROCESSOR, MachineContent.PROCESSOR_ITEM, "processorgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.SHREDDER, MachineContent.SHREDDER_ITEM, "shreddergui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.COOKER, MachineContent.COOKER_ITEM, "cookergui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.FABRICATOR, MachineContent.FABRICATOR_ITEM, "fabricatorgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.BIOREACTOR, MachineContent.BIOREACTOR_ITEM, "bioreactorgui.png"));
        registry.add(MachineReiCategory.scaffolder(ReiRecipeTypes.SCAFFOLDER, MachineContent.SCAFFOLDER_ITEM,
            "scaffoldergui.png"));
        registry.add(MachineReiCategory.collector(ReiRecipeTypes.COLLECTOR, MachineContent.COLLECTOR_ITEM,
            "collectorgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.BIOMASS, MachineContent.BIOMASS_GENERATOR_ITEM,
            "biomassgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.SCRUBBER, MachineContent.SCRUBBER_ITEM, "scrubbergui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.ALGAEBIOREACTOR, MachineContent.ALGAEBIOREACTOR_ITEM,
            "algaebioreactorgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.INJECTOR, MachineContent.INJECTOR_ITEM, "injectorgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.HYDROPONIC, MachineContent.HYDROPONIC_ITEM,
            "hydroponicgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.LIGHT, MachineContent.LIGHT_ITEM, "lightgui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.DIFFUSER, MachineContent.DIFFUSER_ITEM, "diffusergui.png"));
        registry.add(new MachineReiCategory(ReiRecipeTypes.OPTIMISER, MachineContent.OPTIMISER_ITEM, "optimisergui.png"));

        registry.addWorkstations(ReiRecipeTypes.PROCESSOR, EntryStacks.of(MachineContent.PROCESSOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.SHREDDER, EntryStacks.of(MachineContent.SHREDDER_ITEM));
        registry.addWorkstations(ReiRecipeTypes.COOKER, EntryStacks.of(MachineContent.COOKER_ITEM));
        registry.addWorkstations(ReiRecipeTypes.FABRICATOR, EntryStacks.of(MachineContent.FABRICATOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.BIOREACTOR, EntryStacks.of(MachineContent.BIOREACTOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.SCAFFOLDER, EntryStacks.of(MachineContent.SCAFFOLDER_ITEM));
        registry.addWorkstations(ReiRecipeTypes.COLLECTOR, EntryStacks.of(MachineContent.COLLECTOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.BIOMASS, EntryStacks.of(MachineContent.BIOMASS_GENERATOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.SCRUBBER, EntryStacks.of(MachineContent.SCRUBBER_ITEM));
        registry.addWorkstations(ReiRecipeTypes.ALGAEBIOREACTOR, EntryStacks.of(MachineContent.ALGAEBIOREACTOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.INJECTOR, EntryStacks.of(MachineContent.INJECTOR_ITEM));
        registry.addWorkstations(ReiRecipeTypes.HYDROPONIC, EntryStacks.of(MachineContent.HYDROPONIC_ITEM));
        registry.addWorkstations(ReiRecipeTypes.LIGHT, EntryStacks.of(MachineContent.LIGHT_ITEM));
        registry.addWorkstations(ReiRecipeTypes.DIFFUSER, EntryStacks.of(MachineContent.DIFFUSER_ITEM));
        registry.addWorkstations(ReiRecipeTypes.OPTIMISER, EntryStacks.of(MachineContent.OPTIMISER_ITEM));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        register(registry, ReiRecipeTypes.PROCESSOR, MachineDisplayRecipeFactory.processor());
        register(registry, ReiRecipeTypes.SHREDDER, MachineDisplayRecipeFactory.shredder());
        register(registry, ReiRecipeTypes.COOKER, MachineDisplayRecipeFactory.cooker());
        register(registry, ReiRecipeTypes.FABRICATOR, MachineDisplayRecipeFactory.fabricator());
        register(registry, ReiRecipeTypes.BIOREACTOR, MachineDisplayRecipeFactory.bioreactor());
        register(registry, ReiRecipeTypes.SCAFFOLDER, MachineDisplayRecipeFactory.scaffolder());
        register(registry, ReiRecipeTypes.COLLECTOR, MachineDisplayRecipeFactory.collector());
        register(registry, ReiRecipeTypes.BIOMASS, MachineDisplayRecipeFactory.biomass());
        register(registry, ReiRecipeTypes.SCRUBBER, MachineDisplayRecipeFactory.scrubber());
        register(registry, ReiRecipeTypes.ALGAEBIOREACTOR, MachineDisplayRecipeFactory.algaeBioreactor());
        register(registry, ReiRecipeTypes.INJECTOR, MachineDisplayRecipeFactory.injector());
        register(registry, ReiRecipeTypes.HYDROPONIC, MachineDisplayRecipeFactory.hydroponic());
        register(registry, ReiRecipeTypes.LIGHT, MachineDisplayRecipeFactory.light());
        register(registry, ReiRecipeTypes.DIFFUSER, MachineDisplayRecipeFactory.diffuser());
        register(registry, ReiRecipeTypes.OPTIMISER, MachineDisplayRecipeFactory.optimiser());
        registry.beginRecipeFiller(FurnaceRecipeDisplay.class)
            .filterType(FurnaceRecipeDisplay.TYPE)
            .fillMultiple((furnace, id) -> MachineReiDisplay.cookerSmelting(furnace));
    }

    private static void register(DisplayRegistry registry, CategoryIdentifier<MachineReiDisplay> category,
        List<MachineDisplayRecipe> recipes) {
        for (MachineDisplayRecipe recipe : recipes) {
            registry.add(new MachineReiDisplay(category, recipe));
        }
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), ProcessorScreen.class,
            ReiRecipeTypes.PROCESSOR);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), ShredderScreen.class,
            ReiRecipeTypes.SHREDDER);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), CookerScreen.class, ReiRecipeTypes.COOKER);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), FabricatorScreen.class,
            ReiRecipeTypes.FABRICATOR);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), BioreactorScreen.class,
            ReiRecipeTypes.BIOREACTOR);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), ScaffolderScreen.class,
            ReiRecipeTypes.SCAFFOLDER);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), CollectorScreen.class,
            ReiRecipeTypes.COLLECTOR);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), BiomassGeneratorScreen.class,
            ReiRecipeTypes.BIOMASS);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), ScrubberScreen.class,
            ReiRecipeTypes.SCRUBBER);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), AlgaeBioreactorScreen.class,
            ReiRecipeTypes.ALGAEBIOREACTOR);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), InjectorScreen.class,
            ReiRecipeTypes.INJECTOR);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), HydroponicScreen.class,
            ReiRecipeTypes.HYDROPONIC);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), LightScreen.class, ReiRecipeTypes.LIGHT);
        registry.registerContainerClickArea(new Rectangle(39, 38, 34, 10), DiffuserScreen.class,
            ReiRecipeTypes.DIFFUSER);
        registry.registerContainerClickArea(new Rectangle(6, 8, 100, 10), OptimiserScreen.class,
            ReiRecipeTypes.OPTIMISER);
    }
}
