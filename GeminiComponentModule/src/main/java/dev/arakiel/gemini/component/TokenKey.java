package dev.arakiel.gemini.component;

import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class TokenKey<T extends ConditionalToken> {
    private static final Map<Identifier, TokenKey<?>> KEYS = new ConcurrentHashMap<>();

    private final Identifier id;
    private final Class<T> type;
    private final Supplier<T> factory;

    public TokenKey(Identifier id, Class<T> type, Supplier<T> factory) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        this.factory = Objects.requireNonNull(factory, "factory");
        TokenKey<?> existing = KEYS.putIfAbsent(id, this);
        if (existing != null && existing != this) {
            throw new IllegalStateException("Conditional token already registered: " + id);
        }
    }

    public Identifier id() {
        return id;
    }

    public Class<T> type() {
        return type;
    }

    public T create() {
        return factory.get();
    }

    public static TokenKey<?> get(Identifier id) {
        return KEYS.get(id);
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
