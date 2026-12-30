package io.moonman.emergingtechnology.integration.jei;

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

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import org.jspecify.annotations.Nullable;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

@JeiPlugin
public final class EmergingTechnologyJeiPlugin implements IModPlugin {
    private @Nullable IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IJeiHelpers helpers = registration.getJeiHelpers();
        IGuiHelper gui = helpers.getGuiHelper();
        IPlatformFluidHelper<?> fluid = helpers.getPlatformFluidHelper();
        registration.addRecipeCategories(
            new MachineJeiCategory(JeiRecipeTypes.PROCESSOR, MachineContent.PROCESSOR_ITEM, "processorgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.SHREDDER, MachineContent.SHREDDER_ITEM, "shreddergui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.COOKER, MachineContent.COOKER_ITEM, "cookergui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.FABRICATOR, MachineContent.FABRICATOR_ITEM, "fabricatorgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.BIOREACTOR, MachineContent.BIOREACTOR_ITEM, "bioreactorgui.png", gui, fluid),
            MachineJeiCategory.scaffolder(JeiRecipeTypes.SCAFFOLDER, MachineContent.SCAFFOLDER_ITEM, "scaffoldergui.png", gui, fluid),
            MachineJeiCategory.collector(JeiRecipeTypes.COLLECTOR, MachineContent.COLLECTOR_ITEM, "collectorgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.BIOMASS, MachineContent.BIOMASS_GENERATOR_ITEM, "biomassgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.SCRUBBER, MachineContent.SCRUBBER_ITEM, "scrubbergui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.ALGAEBIOREACTOR, MachineContent.ALGAEBIOREACTOR_ITEM, "algaebioreactorgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.INJECTOR, MachineContent.INJECTOR_ITEM, "injectorgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.HYDROPONIC, MachineContent.HYDROPONIC_ITEM, "hydroponicgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.LIGHT, MachineContent.LIGHT_ITEM, "lightgui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.DIFFUSER, MachineContent.DIFFUSER_ITEM, "diffusergui.png", gui, fluid),
            new MachineJeiCategory(JeiRecipeTypes.OPTIMISER, MachineContent.OPTIMISER_ITEM, "optimisergui.png", gui, fluid));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(JeiRecipeTypes.PROCESSOR, MachineDisplayRecipeFactory.processor());
        registration.addRecipes(JeiRecipeTypes.SHREDDER, MachineDisplayRecipeFactory.shredder());
        registration.addRecipes(JeiRecipeTypes.COOKER, MachineDisplayRecipeFactory.cooker());
        registration.addRecipes(JeiRecipeTypes.FABRICATOR, MachineDisplayRecipeFactory.fabricator());
        registration.addRecipes(JeiRecipeTypes.BIOREACTOR, MachineDisplayRecipeFactory.bioreactor());
        registration.addRecipes(JeiRecipeTypes.SCAFFOLDER, MachineDisplayRecipeFactory.scaffolder());
        registration.addRecipes(JeiRecipeTypes.COLLECTOR, MachineDisplayRecipeFactory.collector());
        registration.addRecipes(JeiRecipeTypes.BIOMASS, MachineDisplayRecipeFactory.biomass());
        registration.addRecipes(JeiRecipeTypes.SCRUBBER, MachineDisplayRecipeFactory.scrubber());
        registration.addRecipes(JeiRecipeTypes.ALGAEBIOREACTOR, MachineDisplayRecipeFactory.algaeBioreactor());
        registration.addRecipes(JeiRecipeTypes.INJECTOR, MachineDisplayRecipeFactory.injector());
        registration.addRecipes(JeiRecipeTypes.HYDROPONIC, MachineDisplayRecipeFactory.hydroponic());
        registration.addRecipes(JeiRecipeTypes.LIGHT, MachineDisplayRecipeFactory.light());
        registration.addRecipes(JeiRecipeTypes.DIFFUSER, MachineDisplayRecipeFactory.diffuser());
        registration.addRecipes(JeiRecipeTypes.OPTIMISER, MachineDisplayRecipeFactory.optimiser());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(JeiRecipeTypes.PROCESSOR, MachineContent.PROCESSOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.SHREDDER, MachineContent.SHREDDER_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.COOKER, MachineContent.COOKER_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.FABRICATOR, MachineContent.FABRICATOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.BIOREACTOR, MachineContent.BIOREACTOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.SCAFFOLDER, MachineContent.SCAFFOLDER_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.COLLECTOR, MachineContent.COLLECTOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.BIOMASS, MachineContent.BIOMASS_GENERATOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.SCRUBBER, MachineContent.SCRUBBER_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.ALGAEBIOREACTOR, MachineContent.ALGAEBIOREACTOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.INJECTOR, MachineContent.INJECTOR_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.HYDROPONIC, MachineContent.HYDROPONIC_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.LIGHT, MachineContent.LIGHT_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.DIFFUSER, MachineContent.DIFFUSER_ITEM);
        registration.addCraftingStation(JeiRecipeTypes.OPTIMISER, MachineContent.OPTIMISER_ITEM);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(ProcessorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.PROCESSOR);
        registration.addRecipeClickArea(ShredderScreen.class, 39, 38, 34, 10, JeiRecipeTypes.SHREDDER);
        registration.addRecipeClickArea(CookerScreen.class, 39, 38, 34, 10, JeiRecipeTypes.COOKER);
        registration.addRecipeClickArea(FabricatorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.FABRICATOR);
        registration.addRecipeClickArea(BioreactorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.BIOREACTOR);
        registration.addRecipeClickArea(ScaffolderScreen.class, 39, 38, 34, 10, JeiRecipeTypes.SCAFFOLDER);
        registration.addRecipeClickArea(CollectorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.COLLECTOR);
        registration.addRecipeClickArea(BiomassGeneratorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.BIOMASS);
        registration.addRecipeClickArea(ScrubberScreen.class, 39, 38, 34, 10, JeiRecipeTypes.SCRUBBER);
        registration.addRecipeClickArea(AlgaeBioreactorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.ALGAEBIOREACTOR);
        registration.addRecipeClickArea(InjectorScreen.class, 39, 38, 34, 10, JeiRecipeTypes.INJECTOR);
        registration.addRecipeClickArea(HydroponicScreen.class, 39, 38, 34, 10, JeiRecipeTypes.HYDROPONIC);
        registration.addRecipeClickArea(LightScreen.class, 39, 38, 34, 10, JeiRecipeTypes.LIGHT);
        registration.addRecipeClickArea(DiffuserScreen.class, 39, 38, 34, 10, JeiRecipeTypes.DIFFUSER);
        registration.addRecipeClickArea(OptimiserScreen.class, 6, 8, 100, 10, JeiRecipeTypes.OPTIMISER);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        var level = Minecraft.getInstance().level;
        ContextMap context = level == null
            ? ContextMap.builder().buildAndValidate(SlotDisplayContext.CONTEXT)
            : SlotDisplayContext.fromLevel(level);
        List<MachineDisplayRecipe> recipes = jeiRuntime.getRecipeManager().createRecipeLookup(RecipeTypes.SMELTING).get()
            .flatMap(holder -> MachineDisplayRecipeFactory.cookerSmelting(holder, context).stream()).toList();
        jeiRuntime.getRecipeManager().addRecipes(JeiRecipeTypes.COOKER, recipes);
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }
}
