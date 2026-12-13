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

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

// Client setup: registers the machine GUI screens with the vanilla
// MenuScreens map from the client setup event, exactly like the stable
// port. The Dist.CLIENT subscriber keeps this class (and the screen
// classes it touches) off the dedicated server.
@Mod.EventBusSubscriber(modid = MachineContent.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ForgePlatform.biomassMenuType(), BiomassGeneratorScreen::new);
            MenuScreens.register(ForgePlatform.injectorMenuType(), InjectorScreen::new);
            MenuScreens.register(ForgePlatform.batteryMenuType(), BatteryScreen::new);
            MenuScreens.register(ForgePlatform.shredderMenuType(), ShredderScreen::new);
            MenuScreens.register(ForgePlatform.processorMenuType(), ProcessorScreen::new);
            MenuScreens.register(ForgePlatform.cookerMenuType(), CookerScreen::new);
            MenuScreens.register(ForgePlatform.collectorMenuType(), CollectorScreen::new);
            MenuScreens.register(ForgePlatform.optimiserMenuType(), OptimiserScreen::new);
            MenuScreens.register(ForgePlatform.fabricatorMenuType(), FabricatorScreen::new);
            MenuScreens.register(ForgePlatform.bioreactorMenuType(), BioreactorScreen::new);
            MenuScreens.register(ForgePlatform.algaebioreactorMenuType(), AlgaeBioreactorScreen::new);
            MenuScreens.register(ForgePlatform.diffuserMenuType(), DiffuserScreen::new);
            MenuScreens.register(ForgePlatform.lightMenuType(), LightScreen::new);
            MenuScreens.register(ForgePlatform.hydroponicMenuType(), HydroponicScreen::new);
            MenuScreens.register(ForgePlatform.scaffolderMenuType(), ScaffolderScreen::new);
            MenuScreens.register(ForgePlatform.scrubberMenuType(), ScrubberScreen::new);
            MenuScreens.register(ForgePlatform.harvesterMenuType(), HarvesterScreen::new);
            MenuScreens.register(ForgePlatform.aquaponicMenuType(), AquaponicScreen::new);
        });
    }

    // beta.108: wind/tidal rotor renderers (batch 6 pull-forward). The BET
    // fields are published by the platform BET suppliers during registry
    // events, which always run before client setup.
    // Machine content holders stay BlockEntityType<?> in common, so the
    // platform registration narrows them to the exact type it published —
    // the casts are safe by construction.
    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
            (BlockEntityType<WindBlockEntity>)
                MachineContent.WIND_BLOCK_ENTITY_TYPE,
            WindTurbineRenderer::new);
        event.registerBlockEntityRenderer(
            (BlockEntityType<TidalGeneratorBlockEntity>)
                MachineContent.TIDAL_BLOCK_ENTITY_TYPE,
            TidalTurbineRenderer::new);
        // beta.116 (batch 6): the harvester swinging arm + the grow bed
        // medium/water content.
        event.registerBlockEntityRenderer(
            (BlockEntityType<HarvesterBlockEntity>)
                MachineContent.HARVESTER_BLOCK_ENTITY_TYPE,
            HarvesterArmRenderer::new);
        event.registerBlockEntityRenderer(
            (BlockEntityType<HydroponicBlockEntity>)
                MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE,
            HydroponicContentRenderer::new);
        // beta.121: the scrubber fan BER (the stable ScrubberTurbineRenderer) —
        // without it the working state showed only the armless frame and the
        // blades never spun.
        event.registerBlockEntityRenderer(
            (BlockEntityType<ScrubberBlockEntity>)
                MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE,
            ScrubberTurbineRenderer::new);
    }

    private ForgeClientSetup() {
    }
}
