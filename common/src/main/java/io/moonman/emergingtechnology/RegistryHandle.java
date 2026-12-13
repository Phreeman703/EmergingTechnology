package io.moonman.emergingtechnology;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

// Registration handle bound by the platform module during content registration;
// common game code reads the registered object through get().
public final class RegistryHandle<T> {
    private final @Nullable String path;
    private @Nullable Supplier<T> source;

    public RegistryHandle(String path) {
        this.path = path;
    }

    public RegistryHandle(Supplier<T> source) {
        this.path = null;
        this.source = source;
    }

    public @Nullable String getPath() {
        return path;
    }

    public void bind(Supplier<T> source) {
        this.source = source;
    }

    public T get() {
        if (source == null) {
            throw new IllegalStateException("Registry handle is not bound: " + path);
        }
        return source.get();
    }
}
