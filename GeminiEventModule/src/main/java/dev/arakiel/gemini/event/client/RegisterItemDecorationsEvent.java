package dev.arakiel.gemini.event.client;

import dev.arakiel.gemini.event.GeminiEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class RegisterItemDecorationsEvent extends GeminiEvent {
    private final Map<Item, List<GeminiItemDecorator>> decorators = new LinkedHashMap<>();

    public void register(ItemLike itemLike, GeminiItemDecorator decorator) {
        Objects.requireNonNull(itemLike, "itemLike");
        Objects.requireNonNull(decorator, "decorator");
        this.decorators.computeIfAbsent(itemLike.asItem(), ignored -> new ArrayList<>()).add(decorator);
    }

    public Map<Item, List<GeminiItemDecorator>> getDecorators() {
        Map<Item, List<GeminiItemDecorator>> snapshot = new LinkedHashMap<>();
        this.decorators.forEach((item, itemDecorators) ->
                snapshot.put(item, List.copyOf(itemDecorators)));
        return Map.copyOf(snapshot);
    }
}
