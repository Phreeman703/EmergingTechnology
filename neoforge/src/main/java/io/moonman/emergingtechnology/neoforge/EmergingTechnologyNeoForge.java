package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.content.MachineContent;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

import org.slf4j.Logger;

@Mod(MachineContent.MOD_ID)
public final class EmergingTechnologyNeoForge {
    public static final Logger LOGGER = LogUtils.getLogger();

    public EmergingTechnologyNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        NeoForgePlatform.init(modEventBus, modContainer);
        NeoForgeAdapterGameTests.TEST_FUNCTIONS.register(modEventBus);
        NeoForgeMachineGameTests.TEST_FUNCTIONS.register(modEventBus);
        NeoForgeGeneratorGameTests.TEST_FUNCTIONS.register(modEventBus);
        LOGGER.info("[ET] loader=neoforge adapter layer initialized");
    }
}
