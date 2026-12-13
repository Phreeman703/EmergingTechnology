package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.recipes.FabricatorRecipe;
import io.moonman.emergingtechnology.recipes.FabricatorRecipes;

import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

// Fabricator screen (batch 4): program browser (previous/next), start/stop
// printing, the selected program's output icon inside the print cell and the
// status "!" warning with a localized tooltip. Button clicks go through the
// vanilla button-click packet (handleInventoryButtonClick) — the server menu
// forwards ids 100..103 to the tile's clickMenuButton. Ported 1:1 from the
// stable FabricatorScreen / 1.12 FabricatorGui (175x185, buttons at
// (63,57)/(79,57) and (63,73)/(79,73), vertical print fill, icon at (71,35)).
public class FabricatorScreen extends MachineScreen {
    private static final String BUTTON_PROGRAM = "gui.emergingtechnology.fabricator.buttonprogram";
    private static final String BUTTON_REQUIRES = "gui.emergingtechnology.fabricator.buttonrequires";


    private static final Identifier LEFT =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/left.png");
    private static final Identifier RIGHT =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/right.png");
    private static final Identifier PLAY =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/play.png");
    private static final Identifier STOP =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/sprites/gui/buttons/stop.png");

    // 1.12 FabricatorGuiButton protocol (the tile implements 100..103).
    private static final int BTN_PREVIOUS = 100;
    private static final int BTN_NEXT = 101;
    private static final int BTN_PLAY = 102;
    private static final int BTN_STOP = 103;

    private static final int PREV_X = 63;
    private static final int PREV_Y = 57;
    private static final int NEXT_X = 79;
    private static final int NEXT_Y = 57;
    private static final int PLAY_X = 63;
    private static final int PLAY_Y = 73;
    private static final int STOP_X = 79;
    private static final int STOP_Y = 73;
    private static final int BUTTON_SIZE = 16;

    public FabricatorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "fabricatorgui.png", 185);
    }

    @Override
    protected boolean drawProgressArrow() {
        return false; // vertical print fill inside the cell instead
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);

        // 1.12 shouldRenderButton: prev/next/play visible while idle; only
        // stop visible while printing.
        boolean printing = menu.syncedFabricatorPrinting();
        blitButton(graphics, LEFT, PREV_X, PREV_Y, !printing);
        blitButton(graphics, RIGHT, NEXT_X, NEXT_Y, !printing);
        blitButton(graphics, PLAY, PLAY_X, PLAY_Y, !printing);
        blitButton(graphics, STOP, STOP_X, STOP_Y, printing);

        // 1:1 printing progress: vertical fill inside the black cell.
        if (printing) {
            int progress = menu.syncedProgress();
            int maxProgress = menu.syncedMaxProgress();
            if (maxProgress > 0) {
                int scaled = progress * 21 / maxProgress;
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 68, 32, 176f, 29f, 22, 22 - scaled, 256, 256);
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 68, 52, 176f, 51f, scaled, 1, 256, 256);
            }
        }

        // 1.12 status warning: a 5x7 "!" glyph right of the print cell for any
        // status except IDLE (1) / RUNNING (7), tooltip when hovered.
        int statusId = menu.syncedFabricatorStatus();
        boolean warning = statusId != 1 && statusId != 7;
        if (warning) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 90, 32, 176f, 53f, 5, 7, 256, 256);
        }

        // 1.12 GuiFabricatorButton: the selected program's output icon inside
        // the print cell (recipes are static code — safe to build client-side).
        FabricatorRecipes.build();
        int selection = menu.syncedFabricatorSelection();
        FabricatorRecipe recipe = FabricatorRecipes.getRecipeByIndex(selection);
        if (recipe != null) {
            ItemStack output = recipe.getOutput();
            graphics.item(output, 71, 35);
            graphics.itemDecorations(this.font, output, 71, 35);
        }

        String tooltipKey = warning ? statusTooltipKey(statusId) : null;
        if (tooltipKey != null && inLocalRegion(mouseX, mouseY, 90, 32, 5, 7)) {
            graphics.setTooltipForNextFrame(this.font, Component.translatable(tooltipKey), mouseX, mouseY);
        }

        // 1.12 GuiFabricatorButton.createList tooltip: output name /
        // "Program N" / "Requires N <input name>".
        if (recipe != null && inLocalRegion(mouseX, mouseY, 71, 35, 15, 15)) {
            graphics.setTooltipForNextFrame(this.font, List.of(
                recipe.getOutput().getHoverName(),
                Component.translatable(BUTTON_PROGRAM).append(" " + selection),
                Component.translatable(BUTTON_REQUIRES)
                    .append(" " + recipe.cost + " ")
                    .append(recipe.getInput().getHoverName())),
                Optional.empty(), mouseX, mouseY);
        }
    }

    private void blitButton(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, boolean visible) {
        if (visible) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, sprite, x, y, 0f, 0f,
                BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0) {
            int mouseX = (int) event.x();
            int mouseY = (int) event.y();
            boolean printing = menu.syncedFabricatorPrinting();
            if (!printing && inLocalRegion(mouseX, mouseY, PREV_X, PREV_Y, BUTTON_SIZE, BUTTON_SIZE)) {
                clickButton(BTN_PREVIOUS);
                return true;
            }
            if (!printing && inLocalRegion(mouseX, mouseY, NEXT_X, NEXT_Y, BUTTON_SIZE, BUTTON_SIZE)) {
                clickButton(BTN_NEXT);
                return true;
            }
            if (!printing && inLocalRegion(mouseX, mouseY, PLAY_X, PLAY_Y, BUTTON_SIZE, BUTTON_SIZE)) {
                clickButton(BTN_PLAY);
                return true;
            }
            if (printing && inLocalRegion(mouseX, mouseY, STOP_X, STOP_Y, BUTTON_SIZE, BUTTON_SIZE)) {
                clickButton(BTN_STOP);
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

    // Tooltip lang key per 1.12 GuiFabricatorStatus.getMessageForStatus (null = OK/no tooltip).
    private static String statusTooltipKey(int statusId) {
        return switch (statusId) {
            case 0 -> "gui.emergingtechnology.fabricator.error";          // ERROR
            case 2 -> "gui.emergingtechnology.fabricator.fulloutput";     // OUTPUT_FULL
            case 3 -> "gui.emergingtechnology.fabricator.invalidoutput";  // INVALID_OUTPUT
            case 4 -> "gui.emergingtechnology.fabricator.invalidinput";   // INVALID_INPUT
            case 5 -> "gui.emergingtechnology.fabricator.noinput";        // INSUFFICIENT_INPUT
            case 6 -> "gui.emergingtechnology.fabricator.noenergy";       // INSUFFICIENT_ENERGY
            default -> null;                                              // IDLE / RUNNING
        };
    }
}
