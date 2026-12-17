package dev.arakiel.gemini.capability;

import net.minecraft.resources.Identifier;

import java.util.Objects;

public record CapabilityKey<T>(Identifier id) {
    public CapabilityKey {
        Objects.requireNonNull(id, "id");
    }

    public static <T> CapabilityKey<T> create(Identifier id) {
        return new CapabilityKey<>(id);
    }
}
