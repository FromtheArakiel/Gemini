package dev.arakiel.gemini.component.internal.itemstack;

import dev.arakiel.gemini.component.internal.base.ComponentRegistryImpl;
import net.minecraft.resources.Identifier;

final class ComponentRegistryTestSupport {
    private ComponentRegistryTestSupport() {
    }

    static void clear(Identifier... ids) {
        for (Identifier id : ids) {
            ComponentRegistryImpl.INSTANCE.clear(id);
        }
    }
}
