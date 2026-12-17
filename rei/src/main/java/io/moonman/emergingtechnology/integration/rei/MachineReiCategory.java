package io.moonman.emergingtechnology.integration.rei;

import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.recipes.view.FluidDisplayIngredient;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryStacks;

public final class MachineReiCategory implements DisplayCategory<MachineReiDisplay> {
    private static final int WIDTH = 175;
    private static final int TEXT_COLOUR = 0xFF404040;
    private static final int DETAILS_X = 6;
    private static final int DETAILS_Y = 4;
    private static final int DETAILS_LINE_HEIGHT = 10;
    private static final int MAX_DETAILS_WIDTH = 110;
    private static final int PRIMARY_BAR_X = 119;
    private static final int PRIMARY_BAR_Y = 0;
    private static final int PRIMARY_BAR_WIDTH = 56;
    private static final int PRIMARY_BAR_HEIGHT = 17;
    private static final int ENERGY_BAR_Y = 17;
    private static final int SECONDARY_BAR_X = 56;
    private static final int SECONDARY_BAR_Y = 62;
    private static final int SECONDARY_BAR_WIDTH = 58;
    private static final int SECONDARY_BAR_HEIGHT = 18;
    private static final Layout DEFAULT_LAYOUT = new Layout(80, 17, 57, 80, 35);
    private static final Layout SCAFFOLDER_LAYOUT = new Layout(100, 80, 73, 80, 35);
    private static final Layout COLLECTOR_LAYOUT = new Layout(80, 17, 57, 78, 35);

    private final CategoryIdentifier<MachineReiDisplay> category;
    private final Component title;
    private final EntryStack<ItemStack> icon;
    private final Identifier texture;
    private final Layout layout;
    private final boolean energyInPrimaryBar;

    public MachineReiCategory(CategoryIdentifier<MachineReiDisplay> category, Item station, String texture) {
        this(category, station, texture, DEFAULT_LAYOUT);
    }

    public static MachineReiCategory scaffolder(CategoryIdentifier<MachineReiDisplay> category, Item station,
        String texture) {
        return new MachineReiCategory(category, station, texture, SCAFFOLDER_LAYOUT);
    }

    public static MachineReiCategory collector(CategoryIdentifier<MachineReiDisplay> category, Item station,
        String texture) {
        return new MachineReiCategory(category, station, texture, COLLECTOR_LAYOUT);
    }

    private MachineReiCategory(CategoryIdentifier<MachineReiDisplay> category, Item station, String texture,
        Layout layout) {
        this.category = category;
        ItemStack stationStack = new ItemStack(station);
        this.title = stationStack.getHoverName();
        this.icon = EntryStacks.of(stationStack);
        this.texture = Identifier.fromNamespaceAndPath("emergingtechnology", "textures/jei/" + texture);
        this.layout = layout;
        this.energyInPrimaryBar = category == ReiRecipeTypes.SHREDDER || category == ReiRecipeTypes.FABRICATOR
            || category == ReiRecipeTypes.SCAFFOLDER || category == ReiRecipeTypes.BIOMASS
            || category == ReiRecipeTypes.OPTIMISER;
    }

    private record Layout(int height, int secondInputX, int secondInputY, int outputX, int outputY) {
    }

    @Override
    public CategoryIdentifier<MachineReiDisplay> getCategoryIdentifier() {
        return category;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public Renderer getIcon() {
        return icon;
    }

    @Override
    public int getDisplayWidth(MachineReiDisplay display) {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return layout.height();
    }

    @Override
    public int getMaximumDisplaysPerPage() {
        return 2;
    }

    @Override
    public List<Widget> setupDisplay(MachineReiDisplay display, Rectangle bounds) {
        MachineDisplayRecipe recipe = display.recipe();
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createTexturedWidget(texture, bounds));
        if (!recipe.inputs().isEmpty()) {
            widgets.add(Widgets.createSlot(new Point(bounds.x + 17, bounds.y + 35))
                .entry(EntryStacks.of(recipe.inputs().getFirst())).markInput());
        }
        if (recipe.inputs().size() > 1) {
            widgets.add(Widgets.createSlot(new Point(bounds.x + layout.secondInputX(), bounds.y + layout.secondInputY()))
                .entry(EntryStacks.of(recipe.inputs().get(1))).markInput());
        }
        if (!recipe.outputs().isEmpty()) {
            widgets.add(Widgets.createSlot(new Point(bounds.x + layout.outputX(), bounds.y + layout.outputY()))
                .entry(EntryStacks.of(recipe.outputs().getFirst())).markOutput());
        }
        addResourceTooltips(widgets, recipe, bounds);
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
            var font = Minecraft.getInstance().font;
            List<Component> lines = recipe.details();
            for (int i = 0; i < lines.size(); i++) {
                Component line = lines.get(i);
                float scale = Math.min(1.0F, (float) MAX_DETAILS_WIDTH / font.width(line));
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(bounds.x + DETAILS_X, bounds.y + DETAILS_Y + i * DETAILS_LINE_HEIGHT);
                pose.scale(scale);
                graphics.text(font, line, 0, 0, TEXT_COLOUR, false);
                pose.popMatrix();
            }
        }));
        return widgets;
    }

    private void addResourceTooltips(List<Widget> widgets, MachineDisplayRecipe recipe, Rectangle bounds) {
        List<Component> primary = new ArrayList<>();
        List<Component> secondary = new ArrayList<>();
        List<Component> energy = new ArrayList<>();
        if (energyInPrimaryBar) {
            primary.addAll(recipe.energyDetails());
        } else {
            energy.addAll(recipe.energyDetails());
        }
        for (FluidDisplayIngredient fluid : recipe.fluidInputs()) {
            (isPrimary(recipe, fluid) ? primary : secondary).add(fluidText(fluid));
        }
        for (FluidDisplayIngredient fluid : recipe.fluidOutputs()) {
            (isPrimary(recipe, fluid) ? primary : secondary).add(fluidText(fluid));
        }
        if (!primary.isEmpty()) {
            widgets.add(Widgets.createTooltip(new Rectangle(bounds.x + PRIMARY_BAR_X, bounds.y + PRIMARY_BAR_Y,
                PRIMARY_BAR_WIDTH, PRIMARY_BAR_HEIGHT), primary));
        }
        if (!secondary.isEmpty()) {
            widgets.add(Widgets.createTooltip(new Rectangle(bounds.x + SECONDARY_BAR_X, bounds.y + SECONDARY_BAR_Y,
                SECONDARY_BAR_WIDTH, SECONDARY_BAR_HEIGHT), secondary));
        }
        if (!energy.isEmpty()) {
            widgets.add(Widgets.createTooltip(new Rectangle(bounds.x + PRIMARY_BAR_X, bounds.y + ENERGY_BAR_Y,
                PRIMARY_BAR_WIDTH, PRIMARY_BAR_HEIGHT), energy));
        }
    }

    private static boolean isPrimary(MachineDisplayRecipe recipe, FluidDisplayIngredient fluid) {
        return fluid.id().equals(ModFluidIds.WATER) || !hasWater(recipe);
    }

    private static boolean hasWater(MachineDisplayRecipe recipe) {
        for (FluidDisplayIngredient fluid : recipe.fluidInputs()) {
            if (fluid.id().equals(ModFluidIds.WATER)) {
                return true;
            }
        }
        for (FluidDisplayIngredient fluid : recipe.fluidOutputs()) {
            if (fluid.id().equals(ModFluidIds.WATER)) {
                return true;
            }
        }
        return false;
    }

    private static Component fluidText(FluidDisplayIngredient fluid) {
        Identifier id = fluid.id();
        String key = (id.getNamespace().equals("minecraft") ? "block." : "fluid.")
            + id.getNamespace() + "." + id.getPath();
        return Component.translatable(key).append(": " + fluid.amountMb() + " mB");
    }
}
