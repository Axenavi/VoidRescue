package com.axena.voidrescue;

import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class VoidRescue extends JavaPlugin implements Listener {

    private static final int BSTATS_ID = 36209;

    private static final long CHECK_INTERVAL_TICKS = 5L;

    private final Map<UUID, Location> lastGround = new HashMap<>();
    /** Players still falling after a rescue, with the number of rescues since they last landed. */
    private final Map<UUID, Integer> falling = new HashMap<>();

    private UpdateCheck updates;
    private boolean dropAtLastGround;
    private int dropHeight;
    private double landingDamage;
    private boolean landingCanKill;
    private int maxRescues;
    private Set<String> disabledWorlds;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        new Metrics(this, BSTATS_ID);
        updates = new UpdateCheck(this, "Axenavi/VoidRescue", "voidrescue.update");
        Bukkit.getPluginManager().registerEvents(updates, this);
        loadSettings();
        getCommand("voidrescue").setExecutor(new ReloadCommand(this, this::loadSettings));

        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::checkPlayers, CHECK_INTERVAL_TICKS, CHECK_INTERVAL_TICKS);
    }

    private void loadSettings() {
        dropAtLastGround = !"same-spot".equalsIgnoreCase(getConfig().getString("drop-at"));
        dropHeight = Math.max(0, getConfig().getInt("drop-height", 20));
        landingDamage = Math.max(0, getConfig().getDouble("landing-damage", 10));
        landingCanKill = getConfig().getBoolean("landing-can-kill", false);
        maxRescues = Math.max(1, getConfig().getInt("max-rescues-without-landing", 3));
        disabledWorlds = new HashSet<>(getConfig().getStringList("disabled-worlds"));
        updates.setEnabled(getConfig().getBoolean("check-for-updates", true));
    }

    private void checkPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isDead()) continue;

            Location location = player.getLocation();
            Block below = location.getBlock().getRelative(BlockFace.DOWN);
            boolean standing = below.isSolid() && location.getY() - below.getY() <= 1.1;
            if (standing) {
                lastGround.put(player.getUniqueId(), location);
            }
            // The fall damage of the landing has already been dealt by the time this runs.
            if (standing || player.isInWater() || player.isInLava() || player.isInsideVehicle()) {
                falling.remove(player.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            if (rescue(player)) event.setCancelled(true);
        } else if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && falling.remove(player.getUniqueId()) != null) {
            softenLanding(player, event);
        }
    }

    private boolean rescue(Player player) {
        World world = player.getWorld();
        // Void damage can also come from commands and other plugins.
        if (player.getY() >= world.getMinHeight()) return false;
        if (disabledWorlds.contains(world.getName()) || !player.hasPermission("voidrescue.use")) return false;

        int rescues = falling.getOrDefault(player.getUniqueId(), 0);
        if (rescues >= maxRescues) return false;

        Location target = findTarget(player, world);
        if (target == null) return false;

        player.leaveVehicle();
        player.setGliding(false);
        player.setVelocity(new Vector());
        player.setFallDistance(0);
        if (!player.teleport(target)) return false;

        falling.put(player.getUniqueId(), rescues + 1);
        if (world.hasCeiling()) {
            // There is no fall under a roof, so the landing damage is dealt here.
            falling.remove(player.getUniqueId());
            Bukkit.getScheduler().runTask(this, () -> {
                if (player.isOnline() && !player.isDead()) player.damage(limitDamage(player));
            });
        }
        return true;
    }

    /** Returns null when there is nowhere sensible to put the player. */
    private Location findTarget(Player player, World world) {
        Location ground = lastGround.get(player.getUniqueId());
        if (ground != null && !world.equals(ground.getWorld())) ground = null;

        // Falling from the sky would leave the player on top of the Nether roof.
        if (world.hasCeiling()) {
            boolean stillThere = ground != null && ground.getBlock().getRelative(BlockFace.DOWN).isSolid();
            return stillThere ? ground : null;
        }

        Location target = dropAtLastGround && ground != null ? ground.clone() : player.getLocation();
        target.setY(world.getMaxHeight() + dropHeight);
        target.setYaw(player.getYaw());
        target.setPitch(player.getPitch());
        return target;
    }

    private void softenLanding(Player player, EntityDamageEvent event) {
        double damage = limitDamage(player);
        if (damage <= 0) {
            event.setCancelled(true);
        } else {
            event.setDamage(damage);
        }
    }

    private double limitDamage(Player player) {
        return landingCanKill ? landingDamage : Math.min(landingDamage, player.getHealth() - 1);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        forget(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer());
    }

    private void forget(Player player) {
        lastGround.remove(player.getUniqueId());
        falling.remove(player.getUniqueId());
    }
}
