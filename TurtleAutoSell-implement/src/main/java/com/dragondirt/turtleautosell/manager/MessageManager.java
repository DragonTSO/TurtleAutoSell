package com.dragondirt.turtleautosell.manager;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Map;

/**
 * Loads messages from messages.yml and provides formatted message retrieval.
 * All messages support '&' color codes and placeholder replacement.
 */
public class MessageManager {

    private final JavaPlugin plugin;
    private YamlConfiguration config;
    private String prefix;

    public MessageManager(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.saveResource("messages.yml", false);
        File file = new File(plugin.getDataFolder(), "messages.yml");
        config = YamlConfiguration.loadConfiguration(file);
        prefix = colorize(config.getString("prefix", "&8[&6AutoSell&8] "));
    }

    /**
     * Get a formatted message by key, with placeholder replacement.
     * @param key   the message key (e.g. "sold")
     * @param replacements pairs of placeholder → value, e.g. "{amount}", "5"
     * @return colorized message with prefix, or empty string if key not found
     */
    public String get(String key, String... replacements) {
        String raw = config.getString(key);
        if (raw == null) return "";
        String msg = prefix + raw;
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
        }
        return colorize(msg);
    }

    /**
     * Get a raw message without prefix.
     */
    public String getRaw(String key, String... replacements) {
        String raw = config.getString(key);
        if (raw == null) return "";
        String msg = raw;
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
        }
        return colorize(msg);
    }

    /** Send a prefixed message to a player. */
    public void send(Player player, String key, String... replacements) {
        String msg = get(key, replacements);
        if (!msg.isEmpty()) player.sendMessage(msg);
    }

    /** Send a raw (no prefix) message to a player. */
    public void sendRaw(Player player, String key, String... replacements) {
        String msg = getRaw(key, replacements);
        if (!msg.isEmpty()) player.sendMessage(msg);
    }

    /** Send a prefixed message to the player's actionbar. */
    public void sendActionBar(Player player, String key, String... replacements) {
        String text = get(key, replacements);
        if (!text.isEmpty()) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(text));
        }
    }

    private String colorize(String text) {
        return text.replace("&", "§");
    }
}
