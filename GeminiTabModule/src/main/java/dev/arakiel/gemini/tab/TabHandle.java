package dev.arakiel.gemini.tab;

import net.minecraft.resources.Identifier;

import java.util.Objects;

public record TabHandle(Identifier id, String owner, long sequence) {
    public TabHandle {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
    }
}
