package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.machines.cooker.CookerBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Solar cooker screen: no energy bar — the heat bar replaces it (top-right
// primary slot, water sprite), with a hover tooltip; progress arrow centre.
public class CookerScreen extends MachineScreen {

    public CookerScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "cookergui.png");
    }

    @Override
    protected boolean drawEnergyBar() {
        return false;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractLabels(graphics);

        // Heat bar in the primary slot (same sprite geometry as the water bar),
        // hover tooltip with the numeric heat reading like the 1.12
        // getIndicatorData: header + "level/maxK".
        int heat = menu.syncedHeat();
        if (heat > 0) {
            int width = heat * 37 / CookerBlockEntity.HEAT_CAPACITY;
            graphics.blit(GuiPipeline.TEXTURED, texture, GUI_WIDTH - 44, 8, 176f, 0f, width, 7, 256, 256);
        }
        barTooltip(graphics, mouseX, mouseY, GUI_WIDTH - 56, 4, 52, 14,
            "label.heat", heat, CookerBlockEntity.HEAT_CAPACITY, "K");
    }
}
