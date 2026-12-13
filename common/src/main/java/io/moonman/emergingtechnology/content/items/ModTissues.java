package io.moonman.emergingtechnology.content.items;

import io.moonman.emergingtechnology.content.ContentItems;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;

import org.jspecify.annotations.Nullable;

// The mob tissue registry used by the Tissue Bioreactor, the Scaffolder and
// the Empty Syringe sampling. The 1.12 original generated items dynamically;
// the port registers the 7 base tissues statically (stable ModTissueProvider).
// Items are resolved through suppliers at use time.
public final class ModTissues {
    private ModTissues() {
    }

    public record Tissue(String name, String entityId, Supplier<Item> syringe,
        Supplier<Item> sample) {
    }

    private static final List<Tissue> ALL_TISSUES = List.of(
        new Tissue("Cow", "minecraft:cow",
            () -> ContentItems.SYRINGE_COW, () -> ContentItems.SAMPLE_COW),
        new Tissue("Chicken", "minecraft:chicken",
            () -> ContentItems.SYRINGE_CHICKEN, () -> ContentItems.SAMPLE_CHICKEN),
        new Tissue("Pig", "minecraft:pig",
            () -> ContentItems.SYRINGE_PIG, () -> ContentItems.SAMPLE_PIG),
        new Tissue("Horse", "minecraft:horse",
            () -> ContentItems.SYRINGE_HORSE, () -> ContentItems.SAMPLE_HORSE),
        new Tissue("Spider", "minecraft:spider",
            () -> ContentItems.SYRINGE_SPIDER, () -> ContentItems.SAMPLE_SPIDER),
        new Tissue("Slime", "minecraft:slime",
            () -> ContentItems.SYRINGE_SLIME, () -> ContentItems.SAMPLE_SLIME),
        new Tissue("Zombie", "minecraft:zombie",
            () -> ContentItems.SYRINGE_ZOMBIE, () -> ContentItems.SAMPLE_ZOMBIE));

    public static List<Tissue> tissues() {
        return ALL_TISSUES;
    }

    public static @Nullable Tissue byEntityId(String entityId) {
        for (Tissue tissue : ALL_TISSUES) {
            if (tissue.entityId().equalsIgnoreCase(entityId)) {
                return tissue;
            }
        }
        return null;
    }
}
