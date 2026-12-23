package com.axena.voidrescue;

import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateCheckTest {

    private PlayerMock player;
    private UpdateCheck updates;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin("Example", "1.2.0");
        player = server.addPlayer();
        updates = new UpdateCheck(plugin, "Axenavi/Example", "example.update");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void comparesVersionsAsNumbers() {
        assertTrue(UpdateCheck.isNewer("1.10", "1.9"));
        assertTrue(UpdateCheck.isNewer("2.2", "2.1.5"));
        assertTrue(UpdateCheck.isNewer("1.0.1", "1.0"));
        assertFalse(UpdateCheck.isNewer("2.1.0", "2.1"));
        assertFalse(UpdateCheck.isNewer("1.0.0", "1.1.0"));
        assertFalse(UpdateCheck.isNewer("2.0-beta", "1.0"));
    }

    @Test
    void tellsAdmins() {
        updates.found("1.3.0");
        player.setOp(true);
        updates.tell(player);
        assertNotNull(player.nextMessage());
    }

    @Test
    void saysNothingToOtherPlayers() {
        updates.found("1.3.0");
        updates.tell(player);
        assertNull(player.nextMessage());
    }

    @Test
    void saysNothingWhenUpToDate() {
        player.setOp(true);
        updates.found("1.2.0");
        updates.tell(player);
        updates.found(null);
        updates.tell(player);
        assertNull(player.nextMessage());
    }

    @Test
    void saysNothingWhenTurnedOff() {
        player.setOp(true);
        updates.found("1.3.0");
        updates.setEnabled(false);
        updates.tell(player);
        assertNull(player.nextMessage());
    }
}
