package dev.arakiel.gemini.component;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentSyncTest {
    @Test
    void autoSyncedComponentWritesAndAppliesNbt() {
        SyncedComponent source = new SyncedComponent();
        source.value = 37;
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            source.writeSyncPacket(buffer, null);
            SyncedComponent target = new SyncedComponent();
            target.applySyncPacket(buffer);
            assertEquals(37, target.value);
        } finally {
            buffer.release();
        }
    }

    @Test
    void c2sEmptyWriterProducesNoBytes() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ComponentSync.C2SPacketWriter.EMPTY.writeC2SPacket(buffer);
            assertEquals(0, buffer.readableBytes());
            assertTrue(ComponentSync.PlayerPredicate.all().shouldSyncWith(null));
        } finally {
            buffer.release();
        }
    }

    private static final class SyncedComponent implements ComponentSync.AutoSyncedComponent {
        private int value;

        @Override
        public void readFromNbt(CompoundTag tag, RegistryAccess registries) {
            value = tag.getInt("value");
        }

        @Override
        public void writeToNbt(CompoundTag tag, RegistryAccess registries) {
            tag.putInt("value", value);
        }
    }
}
