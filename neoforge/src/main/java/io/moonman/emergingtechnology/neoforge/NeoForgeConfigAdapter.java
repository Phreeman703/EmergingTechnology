package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

// Builds a ModConfigSpec from the common config schema and exposes the loaded
// values as a MultiloaderConfig snapshot.
public final class NeoForgeConfigAdapter {
    private record IntBinding(MultiloaderConfigSchema.IntEntry entry, ModConfigSpec.ConfigValue<Integer> value) {
    }

    private record BoolBinding(MultiloaderConfigSchema.BoolEntry entry, ModConfigSpec.ConfigValue<Boolean> value) {
    }

    private record DoubleBinding(MultiloaderConfigSchema.DoubleEntry entry, ModConfigSpec.ConfigValue<Double> value) {
    }

    private static final List<IntBinding> INT_BINDINGS = new ArrayList<>();
    private static final List<BoolBinding> BOOL_BINDINGS = new ArrayList<>();
    private static final List<DoubleBinding> DOUBLE_BINDINGS = new ArrayList<>();
    public static final ModConfigSpec SPEC = build();

    private static ModConfigSpec build() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
            builder.push(entry.section());
            INT_BINDINGS.add(new IntBinding(entry,
                builder.defineInRange(entry.key(), entry.defaultValue(), entry.min(), entry.max())));
            builder.pop(entry.section().split("\\.").length);
        }
        for (MultiloaderConfigSchema.BoolEntry entry : AdapterConfigSchema.SCHEMA.bools().values()) {
            builder.push(entry.section());
            BOOL_BINDINGS.add(new BoolBinding(entry, builder.define(entry.key(), entry.defaultValue())));
            builder.pop(entry.section().split("\\.").length);
        }
        for (MultiloaderConfigSchema.DoubleEntry entry : AdapterConfigSchema.SCHEMA.doubles().values()) {
            builder.push(entry.section());
            DOUBLE_BINDINGS.add(new DoubleBinding(entry,
                builder.defineInRange(entry.key(), entry.defaultValue(), entry.min(), entry.max())));
            builder.pop(entry.section().split("\\.").length);
        }
        return builder.build();
    }

    public static MultiloaderConfigSchema.MultiloaderConfig currentValues() {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        for (IntBinding binding : INT_BINDINGS) {
            snapshot.setInt(binding.entry().section(), binding.entry().key(), binding.value().get());
        }
        for (BoolBinding binding : BOOL_BINDINGS) {
            snapshot.setBool(binding.entry().section(), binding.entry().key(), binding.value().get());
        }
        for (DoubleBinding binding : DOUBLE_BINDINGS) {
            snapshot.setDouble(binding.entry().section(), binding.entry().key(), binding.value().get());
        }
        return snapshot;
    }

    private NeoForgeConfigAdapter() {
    }
}
