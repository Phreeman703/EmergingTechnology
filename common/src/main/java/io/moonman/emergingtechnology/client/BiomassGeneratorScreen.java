package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Biomass Generator screen: energy bar only (no fluid/nutrient tanks), the
// 1.12 texture kept its original name (biomass, not biomassgenerator).
public class BiomassGeneratorScreen extends MachineScreen {
    public BiomassGeneratorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "biomassgui.png");
    }
}
