package io.moonman.emergingtechnology.recipes.view;

import java.util.List;

import net.minecraft.resources.Identifier;

public record FluidDisplayIngredient(Identifier id, long amountMb) {
    public static FluidDisplayIngredient of(Identifier id, long amountMb) {
        return new FluidDisplayIngredient(id, amountMb);
    }

    public static List<FluidDisplayIngredient> list(Identifier id, long amountMb) {
        return List.of(of(id, amountMb));
    }

    public long toPlatformAmount(long bucketAmount) {
        return amountMb * bucketAmount / 1000;
    }
}
