package dev.arakiel.gemini.event;

import dev.arakiel.gemini.event.entity.player.PlayerXpPickupEvent;
import dev.arakiel.gemini.event.server.PlayerLoggedInEvent;
import dev.arakiel.gemini.event.server.PlayerLoggedOutEvent;
import dev.arakiel.gemini.event.server.ServerLifecycleEvent;
import dev.arakiel.gemini.event.server.ServerTickEvent;
import net.minecraft.SharedConstants;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SelectedEventContractTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void serverLifecycleExposesEveryStageAndSourceServer() {
        MinecraftServer server = mock(MinecraftServer.class);

        for (ServerLifecycleEvent.Stage stage : ServerLifecycleEvent.Stage.values()) {
            ServerLifecycleEvent event = new ServerLifecycleEvent(server, stage);
            assertSame(server, event.getServer());
            assertEquals(stage, event.getStage());
        }
        assertThrows(
                UnsupportedOperationException.class,
                () -> new ServerLifecycleEvent(server, ServerLifecycleEvent.Stage.STARTED)
                        .setCanceled(true)
        );
    }

    @Test
    void serverTickExposesPreAndPostPhases() {
        MinecraftServer server = mock(MinecraftServer.class);

        for (ServerTickEvent.Phase phase : ServerTickEvent.Phase.values()) {
            ServerTickEvent event = new ServerTickEvent(server, phase);
            assertSame(server, event.getServer());
            assertEquals(phase, event.getPhase());
        }
    }

    @Test
    void loginAndLogoutExposeThePlayer() {
        Player player = mock(Player.class);

        PlayerLoggedInEvent loggedIn = new PlayerLoggedInEvent(player);
        PlayerLoggedOutEvent loggedOut = new PlayerLoggedOutEvent(player);

        assertSame(player, loggedIn.getPlayer());
        assertSame(player, loggedOut.getPlayer());
    }

    @Test
    void xpPickupIsCancelableAndClampsMutableAmount() {
        Player player = mock(Player.class);
        ExperienceOrb orb = mock(ExperienceOrb.class);
        PlayerXpPickupEvent event = new PlayerXpPickupEvent(player, orb, 12);

        assertTrue(event.isCancelable());
        assertSame(player, event.getPlayer());
        assertSame(orb, event.getOrb());
        assertEquals(12, event.getAmount());

        event.setAmount(7);
        assertEquals(7, event.getAmount());
        event.setAmount(-1);
        assertEquals(0, event.getAmount());

        event.setCanceled(true);
        assertTrue(event.isCanceled());
        event.setCanceled(false);
        assertFalse(event.isCanceled());
    }

    @Test
    void xpPickupUsesBusCancellationSemantics() {
        GeminiEventBus bus = new GeminiEventBus();
        Player player = mock(Player.class);
        ExperienceOrb orb = mock(ExperienceOrb.class);
        bus.listen(PlayerXpPickupEvent.class, event -> event.setCanceled(true));

        PlayerXpPickupEvent event = bus.post(new PlayerXpPickupEvent(player, orb, 4));

        assertTrue(event.isCanceled());
    }
}
