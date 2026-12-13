package io.moonman.emergingtechnology.fabric;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.MachineContent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.concurrent.atomic.AtomicReference;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import org.slf4j.LoggerFactory;

// JSON config with hot reload. The file is written with the full schema
// defaults on first run, loaded eagerly at init and re-read by a daemon watch
// thread when the file is modified OR atomically replaced (ENTRY_CREATE).
// Values are clamped to the schema ranges; there is no loader config system
// on Fabric, hence the manual file.
public final class FabricConfigAdapter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final AtomicReference<MultiloaderConfigSchema.MultiloaderConfig> CURRENT =
        new AtomicReference<>(new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA));

    public static void load(Path path) {
        reload(path);
        startWatcher(path);
    }

    public static MultiloaderConfigSchema.MultiloaderConfig currentValues() {
        return CURRENT.get();
    }

    // Synchronous re-read; also used by the hot-reload gametest. Returns
    // whether the file was read and applied successfully.
    public static synchronized boolean reload(Path path) {
        try {
            if (!Files.exists(path)) {
                writeDefaults(path);
            }
            JsonObject root = GSON.fromJson(Files.readString(path), JsonObject.class);
            if (root == null) {
                root = new JsonObject();
            }
            MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
            for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
                JsonObject section = sectionOrNull(root, entry.section());
                int value = entry.defaultValue();
                if (section != null && section.has(entry.key())) {
                    value = clamp(section.get(entry.key()).getAsInt(), entry.min(), entry.max());
                }
                snapshot.setInt(entry.section(), entry.key(), value);
            }
            for (MultiloaderConfigSchema.BoolEntry entry : AdapterConfigSchema.SCHEMA.bools().values()) {
                JsonObject section = sectionOrNull(root, entry.section());
                boolean value = entry.defaultValue();
                if (section != null && section.has(entry.key())) {
                    value = section.get(entry.key()).getAsBoolean();
                }
                snapshot.setBool(entry.section(), entry.key(), value);
            }
            for (MultiloaderConfigSchema.DoubleEntry entry : AdapterConfigSchema.SCHEMA.doubles().values()) {
                JsonObject section = sectionOrNull(root, entry.section());
                double value = entry.defaultValue();
                if (section != null && section.has(entry.key())) {
                    value = clamp(section.get(entry.key()).getAsDouble(), entry.min(), entry.max());
                }
                snapshot.setDouble(entry.section(), entry.key(), value);
            }
            CURRENT.set(snapshot);
            LoggerFactory.getLogger(MachineContent.MOD_ID).info(
                "[ET] fabric config loaded from {}", path.getFileName());
            return true;
        } catch (Exception error) {
            LoggerFactory.getLogger(MachineContent.MOD_ID).warn(
                "[ET] fabric config reload failed for {}: {}", path.getFileName(), error.toString());
            return false;
        }
    }

    private static JsonObject sectionOrNull(JsonObject root, String name) {
        return root.has(name) && root.get(name).isJsonObject() ? root.getAsJsonObject(name) : null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void writeDefaults(Path path) throws Exception {
        JsonObject root = new JsonObject();
        for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
            sectionWithDefault(root, entry.section()).addProperty(entry.key(), entry.defaultValue());
        }
        for (MultiloaderConfigSchema.BoolEntry entry : AdapterConfigSchema.SCHEMA.bools().values()) {
            sectionWithDefault(root, entry.section()).addProperty(entry.key(), entry.defaultValue());
        }
        for (MultiloaderConfigSchema.DoubleEntry entry : AdapterConfigSchema.SCHEMA.doubles().values()) {
            sectionWithDefault(root, entry.section()).addProperty(entry.key(), entry.defaultValue());
        }
        Files.createDirectories(path.getParent());
        // Atomic replace so the watcher sees a complete file.
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(root));
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
    }

    private static JsonObject sectionWithDefault(JsonObject root, String name) {
        JsonObject section = root.has(name) && root.get(name).isJsonObject()
            ? root.getAsJsonObject(name)
            : new JsonObject();
        if (!root.has(name)) {
            root.add(name, section);
        }
        return section;
    }

    private static void startWatcher(Path path) {
        try {
            WatchService watcher = path.getParent().getFileSystem().newWatchService();
            path.getParent().register(watcher,
                StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_CREATE);
            Thread thread = new Thread(() -> {
                while (true) {
                    try {
                        WatchKey key = watcher.take();
                        for (var event : key.pollEvents()) {
                            if (event.context().toString().equals(path.getFileName().toString())) {
                                // The success/failure log is emitted by reload().
                                reload(path);
                            }
                        }
                        key.reset();
                    } catch (InterruptedException interrupted) {
                        return;
                    }
                }
            }, "emergingtechnology-config-watcher");
            thread.setDaemon(true);
            thread.start();
        } catch (Exception error) {
            LoggerFactory.getLogger(MachineContent.MOD_ID).warn(
                "[ET] fabric config watcher unavailable: {}", error.toString());
        }
    }

    private FabricConfigAdapter() {
    }
}
