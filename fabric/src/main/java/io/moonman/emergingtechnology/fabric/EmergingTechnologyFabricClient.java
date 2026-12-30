package io.moonman.emergingtechnology.fabric;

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

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;

// Fabric client entry point: registers machine GUI screens and block entity
// renderers in the vanilla client registries.
public final class EmergingTechnologyFabricClient implements ClientModInitializer {
    private static final String NUTRIENT_STILL_MODEL = "block/nutrient_still";
    private static final String NUTRIENT_FLOW_MODEL = "block/nutrient_flow";
    private static final String CARBON_DIOXIDE_MODEL = "block/carbondioxide";

    @Override
    // BET holders stay BlockEntityType<?> in common; the client casts them
    // to the exact type just registered — safe by construction.
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        registerScreen(FabricPlatform.biomassMenuType(), BiomassGeneratorScreen::new);
        registerScreen(FabricPlatform.injectorMenuType(), InjectorScreen::new);
        registerScreen(FabricPlatform.batteryMenuType(),
            BatteryScreen::new);
        registerScreen(FabricPlatform.shredderMenuType(),
            ShredderScreen::new);
        registerScreen(FabricPlatform.processorMenuType(),
            ProcessorScreen::new);
        registerScreen(FabricPlatform.cookerMenuType(),
            CookerScreen::new);
        registerScreen(FabricPlatform.collectorMenuType(),
            CollectorScreen::new);
        registerScreen(FabricPlatform.optimiserMenuType(),
            OptimiserScreen::new);
        registerScreen(FabricPlatform.fabricatorMenuType(),
            FabricatorScreen::new);
        registerScreen(FabricPlatform.bioreactorMenuType(),
            BioreactorScreen::new);
        registerScreen(FabricPlatform.algaebioreactorMenuType(),
            AlgaeBioreactorScreen::new);
        registerScreen(FabricPlatform.diffuserMenuType(),
            DiffuserScreen::new);
        registerScreen(FabricPlatform.lightMenuType(),
            LightScreen::new);
        registerScreen(FabricPlatform.hydroponicMenuType(),
            HydroponicScreen::new);
        registerScreen(FabricPlatform.scaffolderMenuType(),
            ScaffolderScreen::new);
        registerScreen(FabricPlatform.scrubberMenuType(),
            ScrubberScreen::new);
        registerScreen(FabricPlatform.harvesterMenuType(),
            HarvesterScreen::new);
        registerScreen(FabricPlatform.aquaponicMenuType(),
            AquaponicScreen::new);

        // beta.108: wind/tidal rotor renderers (batch 6 pull-forward). The BET
        // fields are published during mod init, before the client initializer.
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
        // beta.121: the scrubber fan BER (the stable ScrubberTurbineRenderer).
        registerRenderer(
            (BlockEntityType<ScrubberBlockEntity>)
                MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE,
            ScrubberTurbineRenderer::new);

        registerFluid(FabricPlatform.NUTRIENT_SOURCE, NUTRIENT_STILL_MODEL, NUTRIENT_FLOW_MODEL);
        registerFluid(FabricPlatform.NUTRIENT_FLOWING, NUTRIENT_STILL_MODEL, NUTRIENT_FLOW_MODEL);
        registerFluid(FabricPlatform.CARBON_DIOXIDE_SOURCE, CARBON_DIOXIDE_MODEL, CARBON_DIOXIDE_MODEL);
        registerFluid(FabricPlatform.CARBON_DIOXIDE_FLOWING, CARBON_DIOXIDE_MODEL, CARBON_DIOXIDE_MODEL);
    }

    private static void registerFluid(Fluid fluid, String still, String flowing) {
        Material stillMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, still));
        Material flowingMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, flowing));
        FluidRenderingRegistry.register(fluid,
            new FluidModel.Unbaked(stillMaterial, flowingMaterial, stillMaterial, null));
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
}
