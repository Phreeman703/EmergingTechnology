package io.moonman.emergingtechnology.integration.jei;

import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.recipes.view.FluidDisplayIngredient;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipe;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

public final class MachineJeiCategory extends AbstractRecipeCategory<MachineDisplayRecipe> {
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

    private final IDrawable background;
    private final IPlatformFluidHelper<?> fluidHelper;
    private final Layout layout;
    private final boolean energyInPrimaryBar;

    public MachineJeiCategory(IRecipeType<MachineDisplayRecipe> type, Item station, String texture, IGuiHelper guiHelper,
        IPlatformFluidHelper<?> fluidHelper) {
        this(type, station, texture, guiHelper, fluidHelper, DEFAULT_LAYOUT);
    }

    public static MachineJeiCategory scaffolder(IRecipeType<MachineDisplayRecipe> type, Item station, String texture,
        IGuiHelper guiHelper, IPlatformFluidHelper<?> fluidHelper) {
        return new MachineJeiCategory(type, station, texture, guiHelper, fluidHelper, SCAFFOLDER_LAYOUT);
    }

    public static MachineJeiCategory collector(IRecipeType<MachineDisplayRecipe> type, Item station, String texture,
        IGuiHelper guiHelper, IPlatformFluidHelper<?> fluidHelper) {
        return new MachineJeiCategory(type, station, texture, guiHelper, fluidHelper, COLLECTOR_LAYOUT);
    }

    private MachineJeiCategory(IRecipeType<MachineDisplayRecipe> type, Item station, String texture, IGuiHelper guiHelper,
        IPlatformFluidHelper<?> fluidHelper, Layout layout) {
        super(type, new ItemStack(station).getHoverName(), guiHelper.createDrawableItemStack(new ItemStack(station)),
            WIDTH, layout.height());
        Identifier textureId = Identifier.fromNamespaceAndPath("emergingtechnology", "textures/jei/" + texture);
        this.background = guiHelper.createDrawable(textureId, 0, 0, WIDTH, layout.height());
        this.fluidHelper = fluidHelper;
        this.layout = layout;
        this.energyInPrimaryBar = type == JeiRecipeTypes.SHREDDER || type == JeiRecipeTypes.FABRICATOR
            || type == JeiRecipeTypes.SCAFFOLDER || type == JeiRecipeTypes.BIOMASS || type == JeiRecipeTypes.OPTIMISER;
    }

    private record Layout(int height, int secondInputX, int secondInputY, int outputX, int outputY) {
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MachineDisplayRecipe recipe, IFocusGroup focuses) {
        if (!recipe.inputs().isEmpty()) {
            IRecipeSlotBuilder input = builder.addInputSlot(17, 35).setStandardSlotBackground();
            input.add(recipe.inputs().getFirst());
        }
        if (recipe.inputs().size() > 1) {
            builder.addInputSlot(layout.secondInputX(), layout.secondInputY()).setStandardSlotBackground()
                .add(recipe.inputs().get(1));
        }
        if (!recipe.outputs().isEmpty()) {
            builder.addOutputSlot(layout.outputX(), layout.outputY()).setStandardSlotBackground()
                .add(recipe.outputs().getFirst());
        }
        for (FluidDisplayIngredient fluid : recipe.fluidInputs()) {
            JeiFluidIngredients.add(builder.addInvisibleIngredients(RecipeIngredientRole.INPUT), fluidHelper, fluid);
        }
        for (FluidDisplayIngredient fluid : recipe.fluidOutputs()) {
            JeiFluidIngredients.add(builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT), fluidHelper, fluid);
        }
    }

    @Override
    public void draw(MachineDisplayRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics,
        double mouseX, double mouseY) {
        background.draw(guiGraphics);
        List<Component> lines = recipe.details();
        var font = Minecraft.getInstance().font;
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            float scale = Math.min(1.0F, (float) MAX_DETAILS_WIDTH / font.width(line));
            var pose = guiGraphics.pose();
            pose.pushMatrix();
            pose.translate(DETAILS_X, DETAILS_Y + i * DETAILS_LINE_HEIGHT);
            pose.scale(scale);
            guiGraphics.text(font, line, 0, 0, TEXT_COLOUR, false);
            pose.popMatrix();
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, MachineDisplayRecipe recipe, IRecipeSlotsView recipeSlotsView,
        double mouseX, double mouseY) {
        int energyY = energyInPrimaryBar ? PRIMARY_BAR_Y : ENERGY_BAR_Y;
        if (!recipe.energyDetails().isEmpty()
            && inRegion(mouseX, mouseY, PRIMARY_BAR_X, energyY, PRIMARY_BAR_WIDTH, PRIMARY_BAR_HEIGHT)) {
            tooltip.addAll(recipe.energyDetails());
        }
        for (FluidDisplayIngredient fluid : recipe.fluidInputs()) {
            addFluidTooltip(tooltip, recipe, fluid, mouseX, mouseY);
        }
        for (FluidDisplayIngredient fluid : recipe.fluidOutputs()) {
            addFluidTooltip(tooltip, recipe, fluid, mouseX, mouseY);
        }
    }

    private static void addFluidTooltip(ITooltipBuilder tooltip, MachineDisplayRecipe recipe, FluidDisplayIngredient fluid,
        double mouseX, double mouseY) {
        boolean primary = fluid.id().equals(ModFluidIds.WATER) || !hasWater(recipe);
        boolean hovered = primary
            ? inRegion(mouseX, mouseY, PRIMARY_BAR_X, PRIMARY_BAR_Y, PRIMARY_BAR_WIDTH, PRIMARY_BAR_HEIGHT)
            : inRegion(mouseX, mouseY, SECONDARY_BAR_X, SECONDARY_BAR_Y, SECONDARY_BAR_WIDTH, SECONDARY_BAR_HEIGHT);
        if (hovered) {
            tooltip.add(fluidText(fluid));
        }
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

    private static boolean inRegion(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static Component fluidText(FluidDisplayIngredient fluid) {
        Identifier id = fluid.id();
        String key = (id.getNamespace().equals("minecraft") ? "block." : "fluid.")
            + id.getNamespace() + "." + id.getPath();
        return Component.translatable(key).append(": " + fluid.amountMb() + " mB");
    }

    @Override
    public Identifier getIdentifier(MachineDisplayRecipe recipe) {
        return recipe.identifier();
    }

    @Override
    public List<Identifier> getSourceRecipeIds(MachineDisplayRecipe recipe) {
        return recipe.sourceRecipeIds();
    }

    @Override
    public boolean needsRecipeBorder() {
        return false;
    }
}
