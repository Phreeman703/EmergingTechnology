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

import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

// Fabric client entry point: registers the machine GUI screens with the
// vanilla MenuScreens map (the fabric-screen-api MenuScreens helper was
// removed; vanilla registration from the client initializer is the
// supported path).
public final class EmergingTechnologyFabricClient implements ClientModInitializer {
    @Override
    // BET holders stay BlockEntityType<?> in common; the client casts them
    // to the exact type just registered — safe by construction.
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        AtomicBoolean checked = new AtomicBoolean();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || !checked.compareAndSet(false, true)) {
                return;
            }
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "adapter"));
            if (tab != null) {
                EmergingTechnologyFabric.LOGGER.info("[ET DEBUG] world creative tab display={} items={} listed={}",
                    tab.shouldDisplay(), tab.getDisplayItems().size(), CreativeModeTabs.tabs().contains(tab));
            }
        });
        MenuScreens.register(FabricPlatform.biomassMenuType(), BiomassGeneratorScreen::new);
        MenuScreens.register(FabricPlatform.injectorMenuType(), InjectorScreen::new);
        MenuScreens.register(FabricPlatform.batteryMenuType(),
            BatteryScreen::new);
        MenuScreens.register(FabricPlatform.shredderMenuType(),
            ShredderScreen::new);
        MenuScreens.register(FabricPlatform.processorMenuType(),
            ProcessorScreen::new);
        MenuScreens.register(FabricPlatform.cookerMenuType(),
            CookerScreen::new);
        MenuScreens.register(FabricPlatform.collectorMenuType(),
            CollectorScreen::new);
        MenuScreens.register(FabricPlatform.optimiserMenuType(),
            OptimiserScreen::new);
        MenuScreens.register(FabricPlatform.fabricatorMenuType(),
            FabricatorScreen::new);
        MenuScreens.register(FabricPlatform.bioreactorMenuType(),
            BioreactorScreen::new);
        MenuScreens.register(FabricPlatform.algaebioreactorMenuType(),
            AlgaeBioreactorScreen::new);
        MenuScreens.register(FabricPlatform.diffuserMenuType(),
            DiffuserScreen::new);
        MenuScreens.register(FabricPlatform.lightMenuType(),
            LightScreen::new);
        MenuScreens.register(FabricPlatform.hydroponicMenuType(),
            HydroponicScreen::new);
        MenuScreens.register(FabricPlatform.scaffolderMenuType(),
            ScaffolderScreen::new);
        MenuScreens.register(FabricPlatform.scrubberMenuType(),
            ScrubberScreen::new);
        MenuScreens.register(FabricPlatform.harvesterMenuType(),
            HarvesterScreen::new);
        MenuScreens.register(FabricPlatform.aquaponicMenuType(),
            AquaponicScreen::new);

        // beta.108: wind/tidal rotor renderers (batch 6 pull-forward). The BET
        // fields are published during mod init, before the client initializer.
        BlockEntityRenderers.register(
            (BlockEntityType<WindBlockEntity>)
                MachineContent.WIND_BLOCK_ENTITY_TYPE,
            WindTurbineRenderer::new);
        BlockEntityRenderers.register(
            (BlockEntityType<TidalGeneratorBlockEntity>)
                MachineContent.TIDAL_BLOCK_ENTITY_TYPE,
            TidalTurbineRenderer::new);
        // beta.116 (batch 6): the harvester swinging arm + the grow bed
        // medium/water content.
        BlockEntityRenderers.register(
            (BlockEntityType<HarvesterBlockEntity>)
                MachineContent.HARVESTER_BLOCK_ENTITY_TYPE,
            HarvesterArmRenderer::new);
        BlockEntityRenderers.register(
            (BlockEntityType<HydroponicBlockEntity>)
                MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE,
            HydroponicContentRenderer::new);
        // beta.121: the scrubber fan BER (the stable ScrubberTurbineRenderer).
        BlockEntityRenderers.register(
            (BlockEntityType<ScrubberBlockEntity>)
                MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE,
            ScrubberTurbineRenderer::new);
    }
}
