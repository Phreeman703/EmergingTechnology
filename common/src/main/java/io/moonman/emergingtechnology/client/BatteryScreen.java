package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

// Battery screen: 175x185 background, energy bar, per-side input/output
// configuration grid (one visible icon per side — it shows the current state
// and clicking toggles it, 1.12 GuiBatteryHandler semantics) and the
// Input/Output counters. The player inventory is the hotbar-only 1.12 layout.
// Buttons are drawn + hit-tested here instead of widget instances: the click
// goes through the vanilla button-click packet, the server menu forwards it
// to the battery tile. Ported from the stable BatteryScreen/TextureButton.
public class BatteryScreen extends MachineScreen {

    private static final Identifier ON = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/on.png");
    private static final Identifier OFF = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/off.png");

    private static final Direction[] SIDES = BatteryBlockEntity.SIDE_ORDER;

    private static final String INPUT_TOOLTIP = "gui.emergingtechnology.battery.inputlabel";
    private static final String OUTPUT_TOOLTIP = "gui.emergingtechnology.battery.outputlabel";

    private static final int INPUT_COLOUR = 0xFF007F0E; // 1.12 VALID_COLOUR (opaque)
    private static final int OUTPUT_COLOUR = 0xFFDE7E37; // 1.12 INVALID_COLOUR (opaque)

    // 1.12 column layout: ON at x=50, OFF at x=93, rows from y=28, 16px step.
    private static final int BUTTON_X_ON = 50;
    private static final int BUTTON_X_OFF = 93;
    private static final int BUTTON_Y_START = 28;
    private static final int BUTTON_SIZE = 16;
    private static final int BUTTON_STEP = 16;

    public BatteryScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "batterygui.png", 185);
    }

    @Override
    protected boolean drawInventoryLabel() {
        return false; // 1.12 BatteryGui drew no "Inventory" label
    }

    @Override
    protected boolean drawProgressArrow() {
        return false; // no progress indicator on the battery
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractLabels(graphics);

        MachineMenu machineMenu = this.menu;
        int sides = machineMenu.syncedSides();

        // Exactly one icon per side is visible: the icon reflects the current
        // state (input -> ON icon on the left, output -> OFF icon on the right).
        for (int i = 0; i < SIDES.length; i++) {
            boolean isInput = (sides & (1 << i)) != 0;
            Identifier icon = isInput ? ON : OFF;
            int iconX = isInput ? BUTTON_X_ON : BUTTON_X_OFF;
            int iconY = BUTTON_Y_START + (i * BUTTON_STEP);
            graphics.blit(GuiPipeline.TEXTURED, icon, iconX, iconY,
                0f, 0f, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
        }

        int input = machineMenu.syncedTotalInput();
        int output = machineMenu.syncedTotalOutput();

        // 1.12 positions: GuiHelper.getFirstField()/getSecondField() shifted
        // left 12 and down 100.
        graphics.text(this.font, "Input", 38, 135, LABEL_COLOUR, false);
        graphics.text(this.font, "+" + input + " RF", 38, 145, INPUT_COLOUR, false);
        graphics.text(this.font, "Output", 93, 135, LABEL_COLOUR, false);
        graphics.text(this.font, "-" + output + " RF", 93, 145, OUTPUT_COLOUR, false);

        // Tooltips (1.12 GuiBatteryHandler.getTooltip): the visible icon
        // describes the toggle action, localized via the 1.12 lang keys.
        for (int i = 0; i < SIDES.length; i++) {
            boolean isInput = (sides & (1 << i)) != 0;
            int iconX = isInput ? BUTTON_X_ON : BUTTON_X_OFF;
            int iconY = BUTTON_Y_START + (i * BUTTON_STEP);
            if (inLocalRegion(mouseX, mouseY, iconX, iconY, BUTTON_SIZE, BUTTON_SIZE)) {
                // The visible icon describes the toggle action: an ON (input)
                // icon turns the side off (output), and vice versa.
                String key = isInput ? OUTPUT_TOOLTIP : INPUT_TOOLTIP;
                graphics.setTooltipForNextFrame(this.font,
                    Component.translatable(key, SIDES[i].name()), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.isLeftMouse()) {
            int mouseX = (int) event.x();
            int mouseY = (int) event.y();
            for (int i = 0; i < SIDES.length; i++) {
                for (int col = 0; col < 2; col++) {
                    int buttonX = (col == 0) ? BUTTON_X_ON : BUTTON_X_OFF;
                    int buttonY = BUTTON_Y_START + (i * BUTTON_STEP);
                    if (inLocalRegion(mouseX, mouseY, buttonX, buttonY, BUTTON_SIZE, BUTTON_SIZE)) {
                        MultiPlayerGameMode gameMode = this.minecraft != null ? this.minecraft.gameMode : null;
                        if (gameMode != null) {
                            // even id = OUTPUT (off), odd id = INPUT (on)
                            gameMode.handleInventoryButtonClick(this.menu.containerId, i * 2 + col);
                        }
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }
}
