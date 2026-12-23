package com.axena.voidrescue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Applies changes to config.yml without a restart. */
public class ReloadCommand implements TabExecutor {

    private final JavaPlugin plugin;
    private final Runnable loadSettings;

    public ReloadCommand(JavaPlugin plugin, Runnable loadSettings) {
        this.plugin = plugin;
        this.loadSettings = loadSettings;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) return false;

        plugin.saveDefaultConfig();
        try {
            // Without this check, a mistake in the file would quietly bring back the default settings.
            new YamlConfiguration().load(new File(plugin.getDataFolder(), "config.yml"));
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().warning("Could not read config.yml: " + e.getMessage());
            sender.sendMessage(Component.text("config.yml has a mistake, so nothing was changed. The console shows where it is.",
                    NamedTextColor.RED));
            return true;
        }
        plugin.reloadConfig();
        loadSettings.run();
        sender.sendMessage(Component.text(plugin.getName() + " reloaded.", NamedTextColor.GREEN));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return args.length == 1 && "reload".startsWith(args[0].toLowerCase(Locale.ROOT)) ? List.of("reload") : List.of();
    }
}
