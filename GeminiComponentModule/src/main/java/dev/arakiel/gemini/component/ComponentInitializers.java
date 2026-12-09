package dev.arakiel.gemini.component;

import dev.arakiel.gemini.component.internal.base.ComponentRegistrationInitializer;

public final class ComponentInitializers {
    private ComponentInitializers() {
    }

    public interface Entity extends ComponentRegistrationInitializer {
        void registerEntityComponentFactories(ComponentFactoryRegistries.Entity registry);
    }
}
