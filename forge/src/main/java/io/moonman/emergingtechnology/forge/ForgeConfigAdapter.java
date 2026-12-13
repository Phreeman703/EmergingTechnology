package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;

import java.util.ArrayList;
import java.util.List;

import net.minecraftforge.common.ForgeConfigSpec;

// Builds a ForgeConfigSpec from the common config schema and exposes the
// loaded values as a MultiloaderConfig snapshot.
public final class ForgeConfigAdapter {
    private record IntBinding(MultiloaderConfigSchema.IntEntry entry, ForgeConfigSpec.IntValue value) {
    }

    private record BoolBinding(MultiloaderConfigSchema.BoolEntry entry, ForgeConfigSpec.BooleanValue value) {
    }

    private record DoubleBinding(MultiloaderConfigSchema.DoubleEntry entry, ForgeConfigSpec.DoubleValue value) {
    }

    private static final List<IntBinding> INT_BINDINGS = new ArrayList<>();
    private static final List<BoolBinding> BOOL_BINDINGS = new ArrayList<>();
    private static final List<DoubleBinding> DOUBLE_BINDINGS = new ArrayList<>();
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC = build();

    private static ForgeConfigSpec build() {
        for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
            BUILDER.push(entry.section());
            INT_BINDINGS.add(new IntBinding(entry,
                BUILDER.defineInRange(entry.key(), entry.defaultValue(), entry.min(), entry.max())));
            BUILDER.pop(entry.section().split("\\.").length);
        }
        for (MultiloaderConfigSchema.BoolEntry entry : AdapterConfigSchema.SCHEMA.bools().values()) {
            BUILDER.push(entry.section());
            BOOL_BINDINGS.add(new BoolBinding(entry, BUILDER.define(entry.key(), entry.defaultValue())));
            BUILDER.pop(entry.section().split("\\.").length);
        }
        for (MultiloaderConfigSchema.DoubleEntry entry : AdapterConfigSchema.SCHEMA.doubles().values()) {
            BUILDER.push(entry.section());
            DOUBLE_BINDINGS.add(new DoubleBinding(entry,
                BUILDER.defineInRange(entry.key(), entry.defaultValue(), entry.min(), entry.max())));
            BUILDER.pop(entry.section().split("\\.").length);
        }
        return BUILDER.build();
    }

    // Values are available once the config has been loaded during mod loading.
    public static MultiloaderConfigSchema.MultiloaderConfig currentValues() {
        MultiloaderConfigSchema.Snapshot snapshot =
            new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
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

    private ForgeConfigAdapter() {
    }
}
