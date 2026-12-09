package dev.arakiel.gemini.component.client.internal.network;

import com.mojang.datafixers.util.Unit;
import dev.arakiel.gemini.component.Component;
import dev.arakiel.gemini.component.ComponentKey;
import dev.arakiel.gemini.component.ComponentProvider;
import dev.arakiel.gemini.component.ComponentSync;
import dev.arakiel.gemini.component.internal.entity.GeminiEntityComponents;
import dev.arakiel.gemini.component.internal.network.ComponentUpdatePayload;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.ApiStatus;

import java.util.Objects;

@ApiStatus.Experimental
public final class C2SMessagingClient {
    private C2SMessagingClient() {
    }

    public static void send(Component component, ComponentSync.C2SPacketWriter writer) {
        LocalPlayer player = Objects.requireNonNull(Minecraft.getInstance().player);
        ComponentProvider provider = (ComponentProvider) (Object) player;
        ComponentKey<?> key = Objects.requireNonNull(
                provider.gemini$getComponentContainer().getKey(component)
        );
        send(key, writer);
    }

    public static void send(ComponentKey<?> key, ComponentSync.C2SPacketWriter writer) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        writer.writeC2SPacket(buffer);
        ComponentUpdatePayload.sendToServer(new ComponentUpdatePayload<>(
                GeminiEntityComponents.C2S_SELF_PACKET_ID,
                Unit.INSTANCE,
                true,
                key.getId(),
                buffer
        ));
    }
}
