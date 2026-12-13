package io.moonman.emergingtechnology.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Typed config schema: platform modules turn this into their native config
// format (Forge/NeoForge TOML specs, Fabric JSON). Reading happens through a
// MultiloaderConfig snapshot before content registration.
public final class MultiloaderConfigSchema {
    public record IntEntry(String section, String key, int defaultValue, int min, int max) {
    }

    public record BoolEntry(String section, String key, boolean defaultValue) {
    }

    public record DoubleEntry(String section, String key, double defaultValue, double min, double max) {
    }

    private final Map<String, IntEntry> ints = new LinkedHashMap<>();
    private final Map<String, BoolEntry> bools = new LinkedHashMap<>();
    private final Map<String, DoubleEntry> doubles = new LinkedHashMap<>();

    public MultiloaderConfigSchema addInt(String section, String key, int defaultValue, int min, int max) {
        ints.put(section + "." + key, new IntEntry(section, key, defaultValue, min, max));
        return this;
    }

    public MultiloaderConfigSchema addBool(String section, String key, boolean defaultValue) {
        bools.put(section + "." + key, new BoolEntry(section, key, defaultValue));
        return this;
    }

    public MultiloaderConfigSchema addDouble(String section, String key, double defaultValue, double min, double max) {
        doubles.put(section + "." + key, new DoubleEntry(section, key, defaultValue, min, max));
        return this;
    }

    public Map<String, IntEntry> ints() {
        return Collections.unmodifiableMap(ints);
    }

    public Map<String, BoolEntry> bools() {
        return Collections.unmodifiableMap(bools);
    }

    public Map<String, DoubleEntry> doubles() {
        return Collections.unmodifiableMap(doubles);
    }

    // Snapshot backed by defaults; platform loaders replace the backing values.
    public static final class Snapshot implements MultiloaderConfig {
        private final Map<String, Integer> intValues = new LinkedHashMap<>();
        private final Map<String, Boolean> boolValues = new LinkedHashMap<>();
        private final Map<String, Double> doubleValues = new LinkedHashMap<>();

        public Snapshot(MultiloaderConfigSchema schema) {
            for (IntEntry entry : schema.ints().values()) {
                intValues.put(entry.section() + "." + entry.key(), entry.defaultValue());
            }
            for (BoolEntry entry : schema.bools().values()) {
                boolValues.put(entry.section() + "." + entry.key(), entry.defaultValue());
            }
            for (DoubleEntry entry : schema.doubles().values()) {
                doubleValues.put(entry.section() + "." + entry.key(), entry.defaultValue());
            }
        }

        public void setInt(String section, String key, int value) {
            intValues.put(section + "." + key, value);
        }

        public void setBool(String section, String key, boolean value) {
            boolValues.put(section + "." + key, value);
        }

        public void setDouble(String section, String key, double value) {
            doubleValues.put(section + "." + key, value);
        }

        @Override
        public int getInt(String section, String key) {
            Integer value = intValues.get(section + "." + key);
            if (value == null) {
                throw new IllegalArgumentException("Unknown int config entry: " + section + "." + key);
            }
            return value;
        }

        @Override
        public boolean getBool(String section, String key) {
            Boolean value = boolValues.get(section + "." + key);
            if (value == null) {
                throw new IllegalArgumentException("Unknown bool config entry: " + section + "." + key);
            }
            return value;
        }

        @Override
        public double getDouble(String section, String key) {
            Double value = doubleValues.get(section + "." + key);
            if (value == null) {
                throw new IllegalArgumentException("Unknown double config entry: " + section + "." + key);
            }
            return value;
        }
    }

    public interface MultiloaderConfig {
        int getInt(String section, String key);

        boolean getBool(String section, String key);

        double getDouble(String section, String key);
    }

    public MultiloaderConfigSchema() {
    }
}
