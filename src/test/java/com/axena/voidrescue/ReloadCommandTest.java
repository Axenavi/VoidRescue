package com.axena.voidrescue;

import org.bukkit.command.Command;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ReloadCommandTest {

    private JavaPlugin plugin;
    private PlayerMock player;
    private ReloadCommand reload;
    private int loads;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin("Example", "1.2.0");
        player = server.addPlayer();
        reload = new ReloadCommand(plugin, () -> loads++);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void write(String config) throws IOException {
        Files.createDirectories(plugin.getDataFolder().toPath());
        Files.writeString(plugin.getDataFolder().toPath().resolve("config.yml"), config);
    }

    private boolean run(String... args) {
        return reload.onCommand(player, mock(Command.class), "example", args);
    }

    @Test
    void readsTheFileAgain() throws IOException {
        write("number: 1");
        assertTrue(run("reload"));
        assertEquals(1, plugin.getConfig().getInt("number"));
        write("number: 2");
        assertTrue(run("reload"));
        assertEquals(2, plugin.getConfig().getInt("number"));
        assertEquals(2, loads);
        assertNotNull(player.nextMessage());
    }

    @Test
    void keepsTheOldSettingsWhenTheFileHasAMistake() throws IOException {
        write("number: 1");
        run("reload");
        write("number: [2");
        assertTrue(run("reload"));
        assertEquals(1, plugin.getConfig().getInt("number"));
        assertEquals(1, loads);
    }

    @Test
    void showsTheUsageForAnythingElse() {
        assertFalse(run());
        assertFalse(run("load"));
        assertEquals(0, loads);
    }

    @Test
    void completesTheCommand() {
        assertEquals(List.of("reload"), reload.onTabComplete(player, mock(Command.class), "example", new String[]{"re"}));
        assertEquals(List.of(), reload.onTabComplete(player, mock(Command.class), "example", new String[]{"x"}));
    }
}
