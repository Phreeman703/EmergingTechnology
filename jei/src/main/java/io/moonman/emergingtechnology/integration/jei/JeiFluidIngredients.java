package io.moonman.emergingtechnology.integration.jei;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;

import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.helpers.IPlatformFluidHelper;

public final class JeiFluidIngredients {
    public static <T> void add(IIngredientAcceptor<?> acceptor, IPlatformFluidHelper<T> helper,
        FluidJeiIngredient ingredient) {
        Identifier id = ingredient.id();
        Holder<Fluid> fluid = BuiltInRegistries.FLUID.get(id)
            .orElseThrow(() -> new IllegalArgumentException("Unknown JEI fluid: " + id));
        long amount = ingredient.amountMb();
        acceptor.add(helper.getFluidIngredientType(), helper.create(fluid, amount));
    }

    public static FluidJeiIngredient of(Identifier id, long amountMb) {
        return new FluidJeiIngredient(id, amountMb);
    }

    public static List<FluidJeiIngredient> list(Identifier id, long amountMb) {
        return List.of(of(id, amountMb));
    }

    private JeiFluidIngredients() {
    }
}
