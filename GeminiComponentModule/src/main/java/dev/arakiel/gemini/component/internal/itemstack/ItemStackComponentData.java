package dev.arakiel.gemini.component.internal.itemstack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.datafixers.util.Pair;
import dev.arakiel.gemini.component.internal.base.ComponentsInternals;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;

public final class ItemStackComponentData {
    private static final Codec<ItemStackComponentData> ENCODE_CODEC =
            CompoundTag.CODEC.xmap(
                    tag -> new ItemStackComponentData(tag, RegistryAccess.EMPTY),
                    data -> data.snapshot().copy()
            );

    static final Codec<ItemStackComponentData> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<ItemStackComponentData, T>> decode(DynamicOps<T> ops, T input) {
            return CompoundTag.CODEC.decode(ops, input).map(pair ->
                    Pair.of(
                            new ItemStackComponentData(pair.getFirst(), providerFromOps(ops)),
                            pair.getSecond()
                    )
            );
        }

        @Override
        public <T> DataResult<T> encode(ItemStackComponentData input, DynamicOps<T> ops, T prefix) {
            return ENCODE_CODEC.encode(input, ops, prefix);
        }
    };

    private static Provider providerFromOps(DynamicOps<?> ops) {
        if (!(ops instanceof RegistryOps<?> registryOps)) {
            return RegistryAccess.EMPTY;
        }

        return new Provider() {
            @Override
            public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
                return BuiltInRegistries.REGISTRY.stream()
                        .map(Registry::key)
                        .map(key -> (ResourceKey<? extends Registry<?>>) key);
            }

            @Override
            public <T> Optional<? extends HolderLookup.RegistryLookup<T>> lookup(
                    ResourceKey<? extends Registry<? extends T>> key
            ) {
                HolderGetter<?> getter = registryOps.getter(key).orElse(null);
                if (getter instanceof HolderLookup.RegistryLookup<?> lookup) {
                    @SuppressWarnings("unchecked")
                    HolderLookup.RegistryLookup<T> typed =
                            (HolderLookup.RegistryLookup<T>) lookup;
                    return Optional.of(typed);
                }
                return Optional.empty();
            }
        };
    }

    static final StreamCodec<RegistryFriendlyByteBuf, ItemStackComponentData> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, data) -> buffer.writeNbt(data.snapshot()),
                    buffer -> {
                        CompoundTag tag = buffer.readNbt();
                        return new ItemStackComponentData(
                                tag == null ? new CompoundTag() : tag,
                                ComponentsInternals.registryLookup(buffer)
                        );
                    }
            );

    private final CompoundTag snapshot;
    private final Provider provider;

    ItemStackComponentData(CompoundTag snapshot, Provider provider) {
        this.snapshot = snapshot.copy();
        this.provider = provider == null ? RegistryAccess.EMPTY : provider;
    }

    CompoundTag snapshot() {
        return this.snapshot.copy();
    }

    Provider provider() {
        return this.provider;
    }

    @Override
    public boolean equals(Object object) {
        return object instanceof ItemStackComponentData other
                && this.snapshot.equals(other.snapshot);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.snapshot);
    }

    @Override
    public String toString() {
        return "ItemStackComponentData" + this.snapshot;
    }
}
