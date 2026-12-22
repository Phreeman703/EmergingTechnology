package io.moonman.emergingtechnology.forge;


import io.moonman.emergingtechnology.client.AlgaeBioreactorScreen;
import io.moonman.emergingtechnology.client.AquaponicScreen;
import io.moonman.emergingtechnology.client.BatteryScreen;
import io.moonman.emergingtechnology.client.BiomassGeneratorScreen;
import io.moonman.emergingtechnology.client.BioreactorScreen;
import io.moonman.emergingtechnology.client.CollectorScreen;
import io.moonman.emergingtechnology.client.CookerScreen;
import io.moonman.emergingtechnology.client.DiffuserScreen;
import io.moonman.emergingtechnology.client.FabricatorScreen;
import io.moonman.emergingtechnology.client.HarvesterArmRenderer;
import io.moonman.emergingtechnology.client.HarvesterScreen;
import io.moonman.emergingtechnology.client.HydroponicContentRenderer;
import io.moonman.emergingtechnology.client.HydroponicScreen;
import io.moonman.emergingtechnology.client.InjectorScreen;
import io.moonman.emergingtechnology.client.LightScreen;
import io.moonman.emergingtechnology.client.OptimiserScreen;
import io.moonman.emergingtechnology.client.ProcessorScreen;
import io.moonman.emergingtechnology.client.ScaffolderScreen;
import io.moonman.emergingtechnology.client.ScrubberScreen;
import io.moonman.emergingtechnology.client.ScrubberTurbineRenderer;
import io.moonman.emergingtechnology.client.ShredderScreen;
import io.moonman.emergingtechnology.client.TidalTurbineRenderer;
import io.moonman.emergingtechnology.client.WindTurbineRenderer;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.generators.TidalGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.WindBlockEntity;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

// Client setup: registers the machine GUI screens in the client registry.
// The Dist.CLIENT subscriber keeps this class (and the screen classes it
// touches) off the dedicated server.
@Mod.EventBusSubscriber(modid = MachineContent.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientSetup {
    private static final String CARBON_DIOXIDE_MODEL = "block/carbondioxide";

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            registerScreen(ForgePlatform.biomassMenuType(), BiomassGeneratorScreen::new);
            registerScreen(ForgePlatform.injectorMenuType(), InjectorScreen::new);
            registerScreen(ForgePlatform.batteryMenuType(), BatteryScreen::new);
            registerScreen(ForgePlatform.shredderMenuType(), ShredderScreen::new);
            registerScreen(ForgePlatform.processorMenuType(), ProcessorScreen::new);
            registerScreen(ForgePlatform.cookerMenuType(), CookerScreen::new);
            registerScreen(ForgePlatform.collectorMenuType(), CollectorScreen::new);
            registerScreen(ForgePlatform.optimiserMenuType(), OptimiserScreen::new);
            registerScreen(ForgePlatform.fabricatorMenuType(), FabricatorScreen::new);
            registerScreen(ForgePlatform.bioreactorMenuType(), BioreactorScreen::new);
            registerScreen(ForgePlatform.algaebioreactorMenuType(), AlgaeBioreactorScreen::new);
            registerScreen(ForgePlatform.diffuserMenuType(), DiffuserScreen::new);
            registerScreen(ForgePlatform.lightMenuType(), LightScreen::new);
            registerScreen(ForgePlatform.hydroponicMenuType(), HydroponicScreen::new);
            registerScreen(ForgePlatform.scaffolderMenuType(), ScaffolderScreen::new);
            registerScreen(ForgePlatform.scrubberMenuType(), ScrubberScreen::new);
            registerScreen(ForgePlatform.harvesterMenuType(), HarvesterScreen::new);
            registerScreen(ForgePlatform.aquaponicMenuType(), AquaponicScreen::new);
            registerRenderers();
        });
    }

    @SubscribeEvent
    public static void onBakeFluidModels(ModelEvent.BakeFluidModels event) {
        registerFluidModel(event, ForgeFluids.NUTRIENT_SOURCE.get(), "block/nutrient_still", "block/nutrient_flow");
        registerFluidModel(event, ForgeFluids.NUTRIENT_FLOWING.get(), "block/nutrient_still", "block/nutrient_flow");
        registerFluidModel(event, ForgeFluids.CARBON_DIOXIDE_SOURCE.get(), CARBON_DIOXIDE_MODEL, CARBON_DIOXIDE_MODEL);
        registerFluidModel(event, ForgeFluids.CARBON_DIOXIDE_FLOWING.get(), CARBON_DIOXIDE_MODEL, CARBON_DIOXIDE_MODEL);
    }

    // beta.108: wind/tidal rotor renderers (batch 6 pull-forward). The BET
    // fields are published by the platform BET suppliers during registry
    // events, which always run before client setup.
    // Machine content holders stay BlockEntityType<?> in common, so the
    // platform registration narrows them to the exact type it published —
    // the casts are safe by construction.
    @SuppressWarnings("unchecked")
    private static void registerRenderers() {
        registerRenderer(
            (BlockEntityType<WindBlockEntity>)
                MachineContent.WIND_BLOCK_ENTITY_TYPE,
            WindTurbineRenderer::new);
        registerRenderer(
            (BlockEntityType<TidalGeneratorBlockEntity>)
                MachineContent.TIDAL_BLOCK_ENTITY_TYPE,
            TidalTurbineRenderer::new);
        // beta.116 (batch 6): the harvester swinging arm + the grow bed
        // medium/water content.
        registerRenderer(
            (BlockEntityType<HarvesterBlockEntity>)
                MachineContent.HARVESTER_BLOCK_ENTITY_TYPE,
            HarvesterArmRenderer::new);
        registerRenderer(
            (BlockEntityType<HydroponicBlockEntity>)
                MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE,
            HydroponicContentRenderer::new);
        // beta.121: the scrubber fan BER (the stable ScrubberTurbineRenderer) —
        // without it the working state showed only the armless frame and the
        // blades never spun.
        registerRenderer(
            (BlockEntityType<ScrubberBlockEntity>)
                MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE,
            ScrubberTurbineRenderer::new);
    }

    private static void registerFluidModel(ModelEvent.BakeFluidModels event, Fluid fluid, String still, String flowing) {
        Material stillMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, still));
        Material flowingMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, flowing));
        FluidModel.Unbaked model = new FluidModel.Unbaked(stillMaterial, flowingMaterial, stillMaterial, null);
        event.register(fluid, model.bake(event.materials(), () -> MachineContent.MOD_ID + ":" + still));
    }

    private static <T extends BlockEntity, S extends BlockEntityRenderState> void registerRenderer(
        BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> constructor) {
        ResourceKey<BlockEntityRendererProvider<?, ?>> key = ResourceKey.create(
            ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type));
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, key, constructor);
    }

    private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(
        MenuType<M> type, MenuScreens.ScreenConstructor<M, U> constructor) {
        ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(
            ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type));
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, key, constructor);
    }

    private ForgeClientSetup() {
    }
}
