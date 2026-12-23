package com.axena.voidrescue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.logging.Level;

/** Looks for a newer release once. It never downloads anything. */
public class UpdateCheck implements Listener {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final JavaPlugin plugin;
    private final String latestUrl;
    private final String permission;
    /** Set from a background thread. Null until a newer version is found. */
    private volatile String newVersion;
    private boolean started;
    private boolean enabled = true;

    public UpdateCheck(JavaPlugin plugin, String repository, String permission) {
        this.plugin = plugin;
        this.latestUrl = "https://github.com/" + repository + "/releases/latest";
        this.permission = permission;
    }

    /** Called on startup and after a reload. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (enabled && !started) {
            started = true;
            start();
        }
    }

    private void start() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                found(fetchLatest());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException | RuntimeException e) {
                plugin.getLogger().log(Level.FINE, "Could not check for updates", e);
            }
        });
    }

    /** The page redirects to the newest release, and its address ends with the version. */
    private String fetchLatest() throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(latestUrl)).timeout(TIMEOUT)
                .method("HEAD", HttpRequest.BodyPublishers.noBody()).build();
        String address = client.send(request, HttpResponse.BodyHandlers.discarding())
                .headers().firstValue("Location").orElse("");
        return address.contains("/tag/v") ? address.substring(address.lastIndexOf("/v") + 2) : null;
    }

    void found(String latest) {
        String current = plugin.getPluginMeta().getVersion();
        if (latest == null || !isNewer(latest, current)) return;
        newVersion = latest;
        plugin.getLogger().info("Version " + latest + " is available, and this server has " + current + ": " + latestUrl);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        tell(event.getPlayer());
    }

    public void tell(Player player) {
        String latest = newVersion;
        if (!enabled || latest == null || !player.hasPermission(permission)) return;
        player.sendMessage(Component.text(plugin.getName() + " " + latest + " is available. Click to open the download page.",
                NamedTextColor.YELLOW).clickEvent(ClickEvent.openUrl(latestUrl)));
    }

    /** Compares numbers, so 1.10 is newer than 1.9, and 2.1 is the same as 2.1.0. */
    static boolean isNewer(String latest, String current) {
        if (!latest.matches("\\d+(\\.\\d+)*") || !current.matches("\\d+(\\.\\d+)*")) return false;
        String[] a = latest.split("\\.");
        String[] b = current.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int difference = Integer.compare(i < a.length ? Integer.parseInt(a[i]) : 0, i < b.length ? Integer.parseInt(b[i]) : 0);
            if (difference != 0) return difference > 0;
        }
        return false;
    }
}
