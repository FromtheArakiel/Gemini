package dev.arakiel.gemini.capability;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

public sealed interface CapabilityContext
        permits EntityCapabilityContext, ItemCapabilityContext {
    @Nullable
    Direction direction();
}
