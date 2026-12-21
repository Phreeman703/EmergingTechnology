package io.moonman.emergingtechnology.integration.rei;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.recipes.view.FluidDisplayIngredient;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipe;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipeFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.JsonOps;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.level.material.Fluid;

import dev.architectury.fluid.FluidStack;

import org.jspecify.annotations.Nullable;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryIngredients;

public final class MachineReiDisplay extends BasicDisplay {
    private final CategoryIdentifier<MachineReiDisplay> category;
    private final MachineDisplayRecipe recipe;

    public MachineReiDisplay(CategoryIdentifier<MachineReiDisplay> category, MachineDisplayRecipe recipe) {
        super(entries(recipe.inputs(), recipe.fluidInputs()), entries(recipe.outputs(), recipe.fluidOutputs()),
            Optional.of(recipe.identifier()));
        this.category = category;
        this.recipe = recipe;
    }

    public MachineDisplayRecipe recipe() {
        return recipe;
    }

    public static List<MachineReiDisplay> cookerSmelting(FurnaceRecipeDisplay furnace) {
        if (MachineConfig.cookerDisabled() || !MachineDisplayRecipeFactory.isSmeltingDisplay(furnace)) {
            return List.of();
        }
        List<ItemStack> inputs = itemStacks(EntryIngredients.ofSlotDisplay(furnace.ingredient())).stream()
            .filter(stack -> stack.has(DataComponents.CONSUMABLE)).toList();
        List<ItemStack> outputs = itemStacks(EntryIngredients.ofSlotDisplay(furnace.result()));
        if (outputs.isEmpty()) {
            return List.of();
        }
        List<MachineReiDisplay> displays = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            Identifier displayId = cookerDisplayId(furnace, outputs, inputs.get(i), i);
            MachineDisplayRecipe recipe = new MachineDisplayRecipe(displayId, List.of(inputs.get(i)), outputs,
                List.of(), List.of(), List.of());
            displays.add(new MachineReiDisplay(ReiRecipeTypes.COOKER, recipe));
        }
        return displays;
    }

    private static Identifier cookerDisplayId(FurnaceRecipeDisplay furnace, List<ItemStack> outputs, ItemStack input,
        int index) {
        StringBuilder identity = new StringBuilder(encodeStack(input));
        for (ItemStack output : outputs) {
            identity.append('|').append(encodeStack(output));
        }
        identity.append('|').append(furnace.duration()).append('|')
            .append(Float.floatToIntBits(furnace.experience())).append('|').append(index);
        return Identifier.fromNamespaceAndPath(MachineContent.MOD_ID,
            "/cooker/smelting/" + sha256(identity.toString()));
    }

    private static String encodeStack(ItemStack stack) {
        return ItemStack.CODEC.encodeStart(
            BasicDisplay.registryAccess().createSerializationContext(JsonOps.INSTANCE), stack).getOrThrow().toString();
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static List<ItemStack> itemStacks(EntryIngredient ingredient) {
        return ingredient.stream().map(EntryStack::getValue).filter(ItemStack.class::isInstance)
            .map(ItemStack.class::cast).map(ItemStack::copy).toList();
    }

    private static List<EntryIngredient> entries(List<ItemStack> stacks, List<FluidDisplayIngredient> fluids) {
        List<EntryIngredient> entries = new ArrayList<>();
        for (ItemStack stack : stacks) {
            entries.add(EntryIngredients.of(stack.copy()));
        }
        for (FluidDisplayIngredient fluid : fluids) {
            entries.add(fluid(fluid));
        }
        return List.copyOf(entries);
    }

    private static EntryIngredient fluid(FluidDisplayIngredient ingredient) {
        Identifier id = ingredient.id();
        Holder<Fluid> fluid = BuiltInRegistries.FLUID.get(id)
            .orElseThrow(() -> new IllegalArgumentException("Unknown REI fluid: " + id));
        long amount = ingredient.toPlatformAmount(FluidStack.bucketAmount());
        return EntryIngredients.ofFluidHolder(fluid, amount);
    }

    @Override
    public CategoryIdentifier<MachineReiDisplay> getCategoryIdentifier() {
        return category;
    }

    @Override
    public @Nullable DisplaySerializer<? extends Display> getSerializer() {
        return null;
    }
}
