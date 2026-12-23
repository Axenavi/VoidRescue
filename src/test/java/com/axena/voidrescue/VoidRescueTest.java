package com.axena.voidrescue;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoidRescueTest {

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void enable(String config) {
        MockBukkit.loadWithConfig(VoidRescue.class,
                new ByteArrayInputStream(("check-for-updates: false\n" + config).getBytes(StandardCharsets.UTF_8)));
    }

    private void standOn(int x, int z) {
        world.getBlockAt(x, 60, z).setType(Material.STONE);
        player.teleport(new Location(world, x + 0.5, 61, z + 0.5));
        server.getScheduler().performTicks(5);
    }

    private EntityDamageEvent fallIntoVoid() {
        player.teleport(new Location(world, 40.5, world.getMinHeight() - 70, 40.5));
        return damage(DamageCause.VOID, 4);
    }

    @SuppressWarnings({"deprecation", "removal"})
    private EntityDamageEvent damage(DamageCause cause, double amount) {
        EntityDamageEvent event = new EntityDamageEvent(player, cause, amount);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void dropsPlayersAboveTheLastGround() {
        enable("drop-height: 20");
        standOn(8, 3);
        assertTrue(fallIntoVoid().isCancelled());
        assertEquals(8.5, player.getX());
        assertEquals(3.5, player.getZ());
        assertEquals(world.getMaxHeight() + 20, player.getY());
    }

    @Test
    void canDropPlayersWhereTheyFell() {
        enable("drop-at: same-spot");
        standOn(8, 3);
        assertTrue(fallIntoVoid().isCancelled());
        assertEquals(40.5, player.getX());
    }

    @Test
    void landingCostsTheConfiguredDamage() {
        enable("landing-damage: 6");
        fallIntoVoid();
        assertEquals(6, damage(DamageCause.FALL, 300).getDamage());
    }

    @Test
    void landingLeavesHalfAHeart() {
        enable("landing-damage: 10");
        player.setHealth(4);
        fallIntoVoid();
        assertEquals(3, damage(DamageCause.FALL, 300).getDamage());
    }

    @Test
    void landingCanKillWhenTurnedOn() {
        enable("landing-damage: 10\nlanding-can-kill: true");
        player.setHealth(4);
        fallIntoVoid();
        assertEquals(10, damage(DamageCause.FALL, 300).getDamage());
    }

    @Test
    void otherFallsAreNotChanged() {
        enable("");
        assertEquals(12, damage(DamageCause.FALL, 12).getDamage());
    }

    @Test
    void theVoidWinsAfterTooManyRescues() {
        enable("max-rescues-without-landing: 2");
        assertTrue(fallIntoVoid().isCancelled());
        assertTrue(fallIntoVoid().isCancelled());
        assertFalse(fallIntoVoid().isCancelled());
    }

    @Test
    void landingResetsTheRescues() {
        enable("max-rescues-without-landing: 1");
        assertTrue(fallIntoVoid().isCancelled());
        standOn(8, 3);
        assertTrue(fallIntoVoid().isCancelled());
    }

    @Test
    void leavesDisabledWorldsAlone() {
        enable("disabled-worlds: [world]");
        assertFalse(fallIntoVoid().isCancelled());
    }

    @Test
    void needsThePermission() {
        enable("");
        player.addAttachment(MockBukkit.createMockPlugin(), "voidrescue.use", false);
        assertFalse(fallIntoVoid().isCancelled());
    }

    @Test
    void ignoresVoidDamageAboveTheVoid() {
        enable("");
        player.teleport(new Location(world, 0, 70, 0));
        assertFalse(damage(DamageCause.VOID, 4).isCancelled());
    }

    private void reload(String config) throws IOException {
        var folder = server.getPluginManager().getPlugin("VoidRescue").getDataFolder().toPath();
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("config.yml"), "check-for-updates: false\n" + config);
        server.dispatchCommand(server.getConsoleSender(), "voidrescue reload");
    }

    @Test
    void reloadAppliesNewSettings() throws IOException {
        enable("disabled-worlds: [world]");
        assertFalse(fallIntoVoid().isCancelled());
        reload("disabled-worlds: []");
        assertTrue(fallIntoVoid().isCancelled());
    }
}
