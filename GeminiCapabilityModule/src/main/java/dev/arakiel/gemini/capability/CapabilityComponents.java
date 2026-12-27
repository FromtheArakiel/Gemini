package dev.arakiel.gemini.capability;

import dev.arakiel.gemini.component.Component;
import dev.arakiel.gemini.component.ComponentKey;

import java.util.Objects;
import java.util.function.Function;

public final class CapabilityComponents {
    private CapabilityComponents() {
    }

    public static <C extends Component, V> CapabilityProvider<V, EntityCapabilityContext> entity(
            ComponentKey<C> key,
            Function<C, V> viewFactory
    ) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(viewFactory, "viewFactory");
        return context -> key.maybeGet(context.entity()).map(viewFactory);
    }

    public static <C extends Component, V> CapabilityProvider<V, ItemCapabilityContext> itemStack(
            ComponentKey<C> key,
            Function<C, V> viewFactory
    ) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(viewFactory, "viewFactory");
        return context -> key.maybeGet(context.stack()).map(viewFactory);
    }

}
