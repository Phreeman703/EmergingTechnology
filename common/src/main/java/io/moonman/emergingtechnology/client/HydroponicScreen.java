package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.helpers.machines.HydroponicHelper;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

// Hydroponic Grow Bed screen: water bar (primary slot), the "Medium"/"Growth"
// info panel (medium name + total growth %) and the per-factor growth
// breakdown on hover over the bed area. The bed's optional energy drain is
// invisible here (as in the original) and growth is probabilistic, so there
// is no progress arrow either. The panel values are computed on the server
// tile and arrive through the menu's synced data slots; the medium name comes
// from the synced medium slot. Ported from the stable HydroponicScreen.
public class HydroponicScreen extends MachineScreen {

    // 1.12 GuiHelper colours: VALID (green ideal boost), INVALID (orange
    // medium without an ideal boost for this plant).
    private static final int VALID_COLOUR = 0xFF007F0E;
    private static final int INVALID_COLOUR = 0xFFDE7E37;

    public HydroponicScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "hydroponicgui.png");
    }

    @Override
    protected boolean drawEnergyBar() {
        return false;
    }

    @Override
    protected boolean drawProgressArrow() {
        return false; // growth is a probability roll, no processing bar
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractLabels(graphics);

        ItemStack contents = this.menu.getSlot(0).getItem();
        int growthMedium = this.menu.syncedGrowthMedium();
        int boostMedium = this.menu.syncedBoostMedium();
        int growthFluid = this.menu.syncedGrowthFluid();
        int boostFluid = this.menu.syncedBoostFluid();
        int growthLight = this.menu.syncedGrowthLight();

        // 1.12 HydroponicGui.drawGuiContainerForegroundLayer: the total growth
        // % is the sum of all displayed factors.
        int total = growthMedium + growthFluid + boostMedium + boostFluid + growthLight;

        int colour = LABEL_COLOUR;
        String mediumName = "";
        if (!contents.isEmpty()) {
            mediumName = HydroponicHelper.isItemStackValid(contents)
                ? contents.getHoverName().getString()
                : "Invalid";
            colour = INVALID_COLOUR;
            if (boostMedium > 0) {
                colour = VALID_COLOUR;
            }
        }

        // 1.12 positions: "Medium" (50,35), up to three name lines from
        // (50,45), "Growth" (105,35), "+N%" (105,45).
        graphics.text(this.font, "Medium", 50, 35, LABEL_COLOUR, false);
        String[] words = mediumName.split(" ");
        int y = 45;
        for (String word : words) {
            graphics.text(this.font, word, 50, y, colour, false);
            y += 10;
            if (y == 75) {
                break;
            }
        }
        graphics.text(this.font, "Growth", 105, 35, LABEL_COLOUR, false);
        graphics.text(this.font, "+" + total + "%", 105, 45, colour, false);

        // 1.12 getHydroponicGrowthData: the per-factor breakdown on hover
        // over the bed area (region (43,29)-(142,55)).
        if (inLocalRegion(mouseX, mouseY, 43, 29, 99, 26)) {
            graphics.setTooltipForNextFrame(this.font, List.of(
                Component.translatable("gui.emergingtechnology.label.growth"),
                factorLine("gui.emergingtechnology.label.basemedium", growthMedium),
                factorLine("gui.emergingtechnology.label.basefluid", growthFluid),
                factorLine("gui.emergingtechnology.label.boostmedium", boostMedium),
                factorLine("gui.emergingtechnology.label.boostfluid", boostFluid),
                factorLine("gui.emergingtechnology.label.boostlight", growthLight)),
                Optional.empty(),
                mouseX, mouseY);
        }
    }

    /** 1.12 appended the value+% right after the label ("Base (Medium): 25%"). */
    private static Component factorLine(String key, int value) {
        return Component.translatable(key).append(value + "%");
    }
}
