package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

// Generic machine screen (multiloader port of the stable MachineScreen):
// background from the per-machine GUI texture, name and inventory labels,
// energy bar (top-right) and progress arrow (centre). 26.2 moved GUI
// rendering to the extract model: everything is drawn in extractLabels
// (local coordinates, before slots are rendered).
// Indicator coordinates follow the 1.12 GuiHelper layout; the bar sprites
// sit to the right of the 175px background in each machine texture.
// The screen reads only the menu's synced data: the client menu has no
// block entity.
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    // Lang keys inside the generic screen are built from this prefix plus
    // the per-machine label key.
    private static final String GUI_KEY_PREFIX = "gui.emergingtechnology.";


    // Background width is 175 for every machine; the 1.12 MachineContainer
    // standard height.
    public static final int GUI_WIDTH = 175;
    public static final int GUI_HEIGHT = 165;

    // 0xFF404040: the 26.2 text pipeline respects the alpha byte — a bare
    // 0x404040 (the 1.12 colour) renders fully transparent, i.e. invisible
    // labels.
    protected static final int LABEL_COLOUR = -12566464;

    // Title starts at x=6; the sheet's resource bar sits at ~118 — stay clear
    // of it (titles that are wider scale down instead).
    private static final int TITLE_MAX_WIDTH = 110;

    protected final Identifier texture;

    public MachineScreen(MachineMenu menu, Inventory playerInventory, Component title, String textureName) {
        this(menu, playerInventory, title, textureName, GUI_HEIGHT);
    }

    // Variant for taller GUIs (the battery is 175x185).
    public MachineScreen(MachineMenu menu, Inventory playerInventory, Component title, String textureName,
        int guiHeight) {
        super(menu, playerInventory, title, GUI_WIDTH, guiHeight);
        this.texture = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "textures/gui/" + textureName);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);

        // Machine background (screen coordinates): MUST be drawn in
        // extractBackground — it runs BEFORE the widgets (vanilla
        // CraftingScreen does the same).
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, this.leftPos, this.topPos,
            0f, 0f, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // Labels (positions per the 1.12 GuiHelper: name top-left, "Inventory"
        // above the hotbar at the right; both are language-bound Components).
        // Title auto-fit: scale down when wider than the space left of the
        // resource bars.
        int titleWidth = this.font.width(this.title);
        if (titleWidth <= TITLE_MAX_WIDTH) {
            graphics.text(this.font, this.title, 6, 8, LABEL_COLOUR, false);
        } else {
            float scale = Math.max(0.5f, (float) TITLE_MAX_WIDTH / titleWidth);
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(6, 8);
            pose.scale(scale, scale);
            graphics.text(this.font, this.title, 0, 0, LABEL_COLOUR, false);
            pose.popMatrix();
        }
        if (drawInventoryLabel()) {
            graphics.text(this.font, this.playerInventoryTitle, 118, this.imageHeight - 95, LABEL_COLOUR, false);
        }

        MachineMenu machineMenu = this.menu;
        boolean hasFluid = machineMenu.syncedMaxFluid() > 0;
        boolean hasNutrient = machineMenu.syncedMaxNutrient() > 0;
        int maxEnergy = machineMenu.syncedMaxEnergy();

        // Bar slots per the 1.12 GUIs: the primary bar sits at (131, 8) — water
        // for the injector. Energy drops to (131, 23) only when the water bar
        // occupies the primary slot. Energy-only machines (biomass) draw at
        // (131, 8), matching their textures.
        int fluid = machineMenu.syncedFluid();
        if (hasFluid && fluid > 0) {
            int width = fluid * 37 / machineMenu.syncedMaxFluid();
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, GUI_WIDTH - 44, 8, 176f, 0f, width, 7, 256, 256);
        }

        int energy = machineMenu.syncedEnergy();
        if (drawEnergyBar() && maxEnergy > 0 && energy > 0) {
            // beta.108 review fix: the diffuser reports its gas through the
            // nutrient pair, so the energy bar must drop below the PRIMARY
            // slot for gas-only machines too (the 1.12 DiffuserGui drew gas
            // at (131,8) and energy at (131,23)).
            int energyY = (hasFluid || (nutrientIsGas() && hasNutrient)) ? 23 : 8;
            int width = energy * 37 / maxEnergy;
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, GUI_WIDTH - 44, energyY, 176f, 9f, width, 7, 256, 256);
        }

        // Nutrient bar (machines with a nutrient tank), 1.12 InjectorGui
        // layout: (70, 67) with the gas sprite (176, 29). A gas machine
        // (nutrientIsGas) draws its bar in the PRIMARY slot (131,8) when
        // there is no fluid bar above it, like the 1.12 DiffuserGui.
        int nutrient = machineMenu.syncedNutrient();
        if (hasNutrient && nutrient > 0) {
            int width = nutrient * 37 / machineMenu.syncedMaxNutrient();
            if (nutrientIsGas() && !hasFluid) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, GUI_WIDTH - 44, 8, 176f, 29f, width, 7, 256, 256);
            } else {
                int[] pos = nutrientBarPosition();
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, pos[0], pos[1], pos[2], pos[3], width, 7, 256, 256);
            }
        }

        // Progress arrow (centre): 34px wide, 10px tall, sprite at (176, 18).
        if (drawProgressArrow()) {
            int progress = machineMenu.syncedProgress();
            int maxProgress = machineMenu.syncedMaxProgress();
            if (maxProgress > 0 && progress > 0) {
                int width = progress * 34 / maxProgress;
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 39, 38, 176f, 18f, width, 10, 256, 256);
            }
            // 1.12 getProgressIndicator: "Progress: N%" over the arrow,
            // region (39,38)-(73,48) (hardcoded English in 1.12).
            if (maxProgress > 0 && inLocalRegion(mouseX, mouseY, 39, 38, 34, 10)) {
                graphics.setTooltipForNextFrame(this.font,
                    Component.literal("Progress: " + (progress * 100 / maxProgress) + "%"), mouseX, mouseY);
            }
        }

        // 1.12 GuiTooltipHelper.getIndicatorData: two-line hover tooltips on
        // the resource bars — localized header + "level/max"+unit. Regions per
        // getRegion(): PRIMARY (119,4) 52x14, SECONDARY (119,19) 52x12, LOWER
        // (66,63) 44x14 (all local coords).
        if (hasFluid) {
            barTooltip(graphics, mouseX, mouseY, 119, 4, 52, 14, "label.fluid", fluid, machineMenu.syncedMaxFluid(), "mB");
        }
        if (drawEnergyBar() && maxEnergy > 0) {
            // beta.108 review fix (2): the tooltip must follow the DRAWN bar —
            // for a gas machine (diffuser) the energy bar sits at (131,23),
            // so the tooltip region moves with it (same condition as the bar
            // coordinates above).
            if (hasFluid || (nutrientIsGas() && hasNutrient)) {
                barTooltip(graphics, mouseX, mouseY, 119, 19, 52, 12, "label.energy", energy, maxEnergy, "RF");
            } else {
                barTooltip(graphics, mouseX, mouseY, 119, 4, 52, 14, "label.energy", energy, maxEnergy, "RF");
            }
        }
        if (hasNutrient) {
            if (nutrientIsGas()) {
                // beta.108 review fix: the diffuser's gas tooltip said the
                // generic "Fluid Storage" — it is Gas Storage, and its
                // region follows the bar (PRIMARY when no fluid bar).
                if (hasFluid) {
                    barTooltip(graphics, mouseX, mouseY, 66, nutrientBarPosition()[1] - 4, 44, 14,
                        "label.gas", nutrient, machineMenu.syncedMaxNutrient(), "mB");
                } else {
                    barTooltip(graphics, mouseX, mouseY, 119, 4, 52, 14,
                        "label.gas", nutrient, machineMenu.syncedMaxNutrient(), "mB");
                }
            } else {
                barTooltip(graphics, mouseX, mouseY, 66, nutrientBarPosition()[1] - 4, 44, 14,
                    "label.fluid", nutrient, machineMenu.syncedMaxNutrient(), "mB");
            }
        }
    }

    /**
     * Whether the energy bar is drawn at all (1:1 with the 1.12 GUIs).
     */
    protected boolean drawEnergyBar() {
        return true;
    }

    /**
     * beta.108: whether the nutrient pair actually carries GAS (the diffuser
     * reports CO2 through FIELD_NUTRIENT — the menu has no dedicated gas
     * field). Gas machines put the bar in the PRIMARY slot when no fluid bar
     * exists and use the "Gas Storage" tooltip; nutrient machines keep the
     * 1.12 InjectorGui layout and the "Fluid Storage" tooltip.
     */
    protected boolean nutrientIsGas() {
        return false;
    }

    /**
     * The nutrient bar position + sheet sprite (local coordinates). 1:1 with
     * the 1.12 InjectorGui.
     */
    protected int[] nutrientBarPosition() {
        return new int[] {70, 67, 176, 29};
    }

    /** 1.12 GuiTooltipHelper.getIndicatorData: two-line bar tooltip (header + "level/max"+unit). */
    protected void barTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
        int x, int y, int width, int height, String labelKey, int value, int max, String unit) {
        if (max > 0 && inLocalRegion(mouseX, mouseY, x, y, width, height)) {
            graphics.setTooltipForNextFrame(this.font,
                List.of(
                    Component.translatable(GUI_KEY_PREFIX + labelKey),
                    Component.literal(value + "/" + max + unit)),
                Optional.empty(),
                mouseX, mouseY);
        }
    }

    /** Mouse (screen coords) vs a GUI-local region — extractLabels receives screen mouse. */
    protected boolean inLocalRegion(int mouseX, int mouseY, int x, int y, int width, int height) {
        final int mx = mouseX - this.leftPos;
        final int my = mouseY - this.topPos;
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    /** Whether the "Inventory" label above the hotbar is drawn (1.12 BatteryGui had none). */
    protected boolean drawInventoryLabel() {
        return true;
    }

    /** Whether the generic centre progress arrow is drawn. */
    protected boolean drawProgressArrow() {
        return true;
    }
}
