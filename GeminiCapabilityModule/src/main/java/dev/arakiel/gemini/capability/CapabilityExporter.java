package dev.arakiel.gemini.capability;

import net.minecraft.resources.Identifier;

public interface CapabilityExporter<T> {
    Identifier id();

    Object export(T capability);
}
