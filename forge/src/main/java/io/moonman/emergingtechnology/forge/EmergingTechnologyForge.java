package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.MachineContent;

import com.mojang.logging.LogUtils;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import org.slf4j.Logger;

@Mod(MachineContent.MOD_ID)
public final class EmergingTechnologyForge {
    public static final Logger LOGGER = LogUtils.getLogger();

    public EmergingTechnologyForge(FMLJavaModLoadingContext context) {
        ForgePlatform.init(context);
        ForgeAdapterGameTests.TEST_FUNCTIONS.register(context.getModBusGroup());
        ForgeMachineGameTests.TEST_FUNCTIONS.register(context.getModBusGroup());
        ForgeGeneratorGameTests.TEST_FUNCTIONS.register(context.getModBusGroup());
        LOGGER.info("[ET] loader=forge production skeleton initialized");
    }
}
