package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.helpers.machines.OptimiserHelper;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

// Algorithmic Optimiser screen: assigns circuit cores to the four boost types
// (fluid/energy/gas/progress, max 5 each) via +/- buttons. Button clicks go
// through the vanilla button-click packet (handleInventoryButtonClick) — the
// server menu forwards id 0..7 to the tile's clickMenuButton. Ported from the
// stable OptimiserScreen (185px height, buttons at x=50/x=93, rows from y=28
// with a 16px step, allocated counts as white numbers in the middle cells).
public class OptimiserScreen extends MachineScreen {

    private static final Identifier DOWN = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/down.png");
    private static final Identifier UP = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/up.png");

    private static final String ADD_TOOLTIP = "gui.emergingtechnology.optimiser.buttonadd";
    private static final String REMOVE_TOOLTIP = "gui.emergingtechnology.optimiser.buttonremove";
    private static final String REMAINING_TOOLTIP = "gui.emergingtechnology.optimiser.remaining";
    private static final String RESOURCE_TOOLTIP = "gui.emergingtechnology.optimiser.resource";
    private static final String PROGRESS_TOOLTIP = "gui.emergingtechnology.optimiser.progress";
    private static final String TARGETS_LABEL = "gui.emergingtechnology.optimiser.targets";
    private static final String TARGETS_EMPTY = "gui.emergingtechnology.optimiser.targets.empty";
    private static final String[] TARGET_BLOCK_KEYS = {
        "block.emergingtechnology.algaebioreactor",
        "block.emergingtechnology.aquaponic",
        "block.emergingtechnology.bioreactor",
        "block.emergingtechnology.fabricator",
        "block.emergingtechnology.injector",
        "block.emergingtechnology.processor",
        "block.emergingtechnology.scaffolder",
        "block.emergingtechnology.scrubber",
        "block.emergingtechnology.shredder"
    };

    private static final int VALUE_COLOUR = -1; // 0xFFFFFFFF, 1.12 LIGHT_COLOUR

    // 1.12 layout: down/remove at x=50, up/add at x=93, rows from y=28 (16px),
    // allocated number at x=81. Buttons are drawn + hit-tested here (the
    // BatteryScreen pattern): the click goes through the vanilla packet.
    private static final int DOWN_X = 50;
    private static final int UP_X = 93;
    private static final int ROW_Y = 28;
    private static final int ROW_STEP = 16;
    private static final int BUTTON_SIZE = 16;
    private static final int VALUE_X = 81;
    private static final int VALUE_Y = 32;
    private static final int ROWS = 4;
    private static final int TARGETS_X = 110;
    private static final int TARGETS_Y = 48;
    private static final int TARGETS_WIDTH = 64;
    private static final int TARGETS_HEIGHT = 14;
    private static final int TARGETS_CENTER_X = 142;
    private static final float TARGETS_SCALE = 0.75f;

    public OptimiserScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "optimisergui.png", 185);
    }

    @Override
    protected boolean drawProgressArrow() {
        return false; // the optimiser processes no items
    }

    private int boostValue(int row) {
        return switch (row) {
            case 0 -> menu.syncedOptFluid();
            case 1 -> menu.syncedOptEnergy();
            case 2 -> menu.syncedOptGas();
            default -> menu.syncedOptProgress();
        };
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractLabels(graphics);

        int targetTotal = menu.syncedOptTargetTotal();
        Component targetLabel = Component.translatable(TARGETS_LABEL, targetTotal);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(TARGETS_CENTER_X, TARGETS_Y);
        pose.scale(TARGETS_SCALE, TARGETS_SCALE);
        graphics.text(this.font, targetLabel, -(this.font.width(targetLabel) / 2), 0, LABEL_COLOUR, false);
        pose.popMatrix();

        int allocated = 0;
        for (int row = 0; row < ROWS; row++) {
            int value = boostValue(row);
            allocated += value;
            graphics.blit(GuiPipeline.TEXTURED, DOWN, DOWN_X, ROW_Y + (row * ROW_STEP),
                0f, 0f, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
            graphics.blit(GuiPipeline.TEXTURED, UP, UP_X, ROW_Y + (row * ROW_STEP),
                0f, 0f, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
            graphics.text(this.font, String.valueOf(value), VALUE_X, VALUE_Y + (row * ROW_STEP), VALUE_COLOUR, false);
        }

        int remaining = menu.syncedOptCores() - allocated;
        if (inLocalRegion(mouseX, mouseY, UP_X, ROW_Y, BUTTON_SIZE, ROW_STEP * ROWS)) {
            actionTooltip(graphics, mouseX, mouseY, ADD_TOOLTIP, remaining);
        }
        if (inLocalRegion(mouseX, mouseY, DOWN_X, ROW_Y, BUTTON_SIZE, ROW_STEP * ROWS)) {
            actionTooltip(graphics, mouseX, mouseY, REMOVE_TOOLTIP, remaining);
        }
        for (int row = 0; row < ROWS; row++) {
            if (inLocalRegion(mouseX, mouseY, 67, ROW_Y + (row * ROW_STEP), 25, 16)) {
                String key = (row == 3) ? PROGRESS_TOOLTIP : RESOURCE_TOOLTIP;
                graphics.setTooltipForNextFrame(this.font,
                    Component.translatable(key, boostValue(row) * 10), mouseX, mouseY);
            }
        }
        if (inLocalRegion(mouseX, mouseY, TARGETS_X, TARGETS_Y, TARGETS_WIDTH, TARGETS_HEIGHT)) {
            targetTooltip(graphics, mouseX, mouseY, targetTotal);
        }
    }

    private void targetTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int targetTotal) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(TARGETS_LABEL, targetTotal));
        if (targetTotal == 0) {
            lines.add(Component.translatable(TARGETS_EMPTY));
        } else {
            for (int type = 0; type < OptimiserHelper.TARGET_TYPE_COUNT; type++) {
                int count = menu.syncedOptTarget(type);
                if (count > 0) {
                    lines.add(Component.translatable(TARGET_BLOCK_KEYS[type]).append(" ×" + count));
                }
            }
        }
        graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
    }

    private void actionTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, String actionKey, int remaining) {
        graphics.setTooltipForNextFrame(this.font,
            List.of(
                Component.translatable(actionKey),
                Component.translatable(REMAINING_TOOLTIP, remaining)),
            Optional.empty(),
            mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.isLeftMouse()) {
            int mouseX = (int) event.x();
            int mouseY = (int) event.y();
            for (int row = 0; row < ROWS; row++) {
                // even id = remove a core (down), odd id = assign (up) — the
                // 1.12 GuiOptimiserHandler protocol the tile implements.
                int buttonY = ROW_Y + (row * ROW_STEP);
                if (inLocalRegion(mouseX, mouseY, DOWN_X, buttonY, BUTTON_SIZE, BUTTON_SIZE)) {
                    clickButton(row * 2);
                    return true;
                }
                if (inLocalRegion(mouseX, mouseY, UP_X, buttonY, BUTTON_SIZE, BUTTON_SIZE)) {
                    clickButton(row * 2 + 1);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    private void clickButton(int buttonId) {
        MultiPlayerGameMode gameMode = this.minecraft != null ? this.minecraft.gameMode : null;
        if (gameMode != null) {
            gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
        }
    }
}
