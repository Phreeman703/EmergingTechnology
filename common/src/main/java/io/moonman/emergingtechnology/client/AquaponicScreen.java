package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import org.jspecify.annotations.Nullable;

// Aquaponic Controller screen: water/nutrient/energy bars, NO progress arrow,
// and the fish-output toggle button (the visible icon shows the CURRENT mode,
// clicking toggles). Button clicks go through the vanilla button-click packet
// (handleInventoryButtonClick) — the server menu forwards ids 0/1 to the
// tile's clickMenuButton. Ported 1:1 from the stable AquaponicScreen /
// 1.12 AquaponicGui (button at (122,42), nutrient bar at (70,107)).
public class AquaponicScreen extends MachineScreen {

    private static final Identifier IN =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/in.png");
    private static final Identifier OUT =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/out.png");

    // 1.12 AquaponicGui button protocol (the tile implements 0/1).
    private static final int BTN_IN = 0;
    private static final int BTN_OUT = 1;

    private static final int BTN_X = 122;
    private static final int BTN_Y = 42;
    private static final int BUTTON_SIZE = 16;

    private static final int TITLE_X = 6;
    private static final int TITLE_Y = 4;
    private static final int TITLE_WIDTH = 110;
    private static final int TITLE_HEIGHT = 14;

    private static final String STRUCTURE_LABEL = "gui.emergingtechnology.aquaponic.structure";
    private static final String STRUCTURE_VALID = "gui.emergingtechnology.aquaponic.structure.valid";
    private static final String STRUCTURE_INVALID = "gui.emergingtechnology.aquaponic.structure.invalid";
    private static final String STRUCTURE_LAYOUT = "gui.emergingtechnology.aquaponic.structure.layout";
    private static final String STRUCTURE_LAYER_BASE = "gui.emergingtechnology.aquaponic.structure.layer.base";
    private static final String STRUCTURE_LAYER_FRAME = "gui.emergingtechnology.aquaponic.structure.layer.frame";
    private static final String STRUCTURE_LAYER_CONTENTS = "gui.emergingtechnology.aquaponic.structure.layer.contents";
    private static final String STRUCTURE_LAYER_OK = "gui.emergingtechnology.aquaponic.structure.layer.ok";
    private static final String STRUCTURE_LAYER_ERRORS = "gui.emergingtechnology.aquaponic.structure.layer.errors";
    private static final String STRUCTURE_FIRST_ERROR = "gui.emergingtechnology.aquaponic.structure.first";
    private static final String FISH_INPUT_LABEL = "gui.emergingtechnology.aquaponic.inputlabel";
    private static final String FISH_OUTPUT_LABEL = "gui.emergingtechnology.aquaponic.outputlabel";

    public AquaponicScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "aquaponicgui.png", 205);
    }

    @Override
    protected boolean drawProgressArrow() {
        // 1:1 with the 1.12 AquaponicGui: no progress arrow (the breeding
        // progress is internal; the bars show water/energy/nutrient only).
        return false;
    }

    @Override
    protected int[] nutrientBarPosition() {
        // 1.12 AquaponicGui: the nutrient bar sits in the bottom slot (70,107)
        // and uses the fluid sprite (176,0).
        return new int[] {70, 107, 176, 0};
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractLabels(graphics);

        // The visible icon shows the CURRENT mode (IN = fish into the tank,
        // OUT = fish to the surplus pool); clicking TOGGLES to the other mode.
        boolean fishOut = menu.syncedFishOutput() == 1;
        blitButton(graphics, IN, BTN_X, BTN_Y, !fishOut);
        blitButton(graphics, OUT, BTN_X, BTN_Y, fishOut);
        if (inLocalRegion(mouseX, mouseY, BTN_X, BTN_Y, BUTTON_SIZE, BUTTON_SIZE)) {
            graphics.setTooltipForNextFrame(this.font,
                Component.translatable(fishOut ? FISH_OUTPUT_LABEL : FISH_INPUT_LABEL), mouseX, mouseY);
        }

        boolean valid = menu.syncedMultiblock() == 1;
        if (inLocalRegion(mouseX, mouseY, TITLE_X, TITLE_Y, TITLE_WIDTH, TITLE_HEIGHT)) {
            List<Component> lines = new ArrayList<Component>();
            lines.add(Component.translatable(STRUCTURE_LABEL));
            lines.add(Component.translatable(valid ? STRUCTURE_VALID : STRUCTURE_INVALID));
            lines.add(Component.translatable(STRUCTURE_LAYOUT));
            addLayerTooltip(lines, STRUCTURE_LAYER_BASE, menu.syncedStructureBaseErrors(),
                menu.syncedStructureBaseFirst());
            addLayerTooltip(lines, STRUCTURE_LAYER_FRAME, menu.syncedStructureFrameErrors(),
                menu.syncedStructureFrameFirst());
            addLayerTooltip(lines, STRUCTURE_LAYER_CONTENTS, menu.syncedStructureContentsErrors(),
                menu.syncedStructureContentsFirst());
            graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    private static void addLayerTooltip(List<Component> lines, String labelKey, int errors,
        @Nullable BlockPos firstError) {
        Component label = Component.translatable(labelKey);
        if (errors == 0) {
            lines.add(Component.translatable(STRUCTURE_LAYER_OK, label));
            return;
        }
        lines.add(Component.translatable(STRUCTURE_LAYER_ERRORS, label, errors));
        if (firstError != null) {
            lines.add(Component.translatable(STRUCTURE_FIRST_ERROR,
                firstError.getX(), firstError.getY(), firstError.getZ()));
        }
    }

    private void blitButton(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, boolean visible) {
        if (visible) {
            graphics.blit(GuiPipeline.TEXTURED, sprite, x, y, 0f, 0f,
                BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.isLeftMouse()) {
            int mouseX = (int) event.x();
            int mouseY = (int) event.y();
            boolean fishOut = menu.syncedFishOutput() == 1;
            if (inLocalRegion(mouseX, mouseY, BTN_X, BTN_Y, BUTTON_SIZE, BUTTON_SIZE)) {
                // Visible button shows the action that will happen on click
                clickButton(fishOut ? BTN_IN : BTN_OUT);
                return true;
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
