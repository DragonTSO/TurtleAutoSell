package com.dragondirt.turtleautosell.impl;

import com.dragondirt.turtleautosell.api.AutoSellManager;
import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.api.SellMode;
import com.dragondirt.turtleautosell.hook.PearlWorthHook;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.util.*;

public class AutoSellManagerImpl implements AutoSellManager {

    private final JavaPlugin plugin;
    private final File dataFolder;
    private final Map<UUID, PlayerSellData> cache = new HashMap<>();

    // Price cache: from prices.yml or PearlWorth
    private final Map<Material, Double> priceCache = new EnumMap<>(Material.class);
    private PearlWorthHook pearlWorthHook;

    public AutoSellManagerImpl(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "data");
        if (!dataFolder.exists()) dataFolder.mkdirs();
        loadPricesFromFile();
    }

    // ─── PearlWorth hook ────────────────────────────────────────────────────

    public void setPearlWorthHook(PearlWorthHook hook) {
        this.pearlWorthHook = hook;
    }

    /**
     * Get price for a material.
     * Priority: PearlWorth (live) → prices.yml cache → -1 (not for sale)
     */
    public double getPrice(Material material) {
        if (pearlWorthHook != null && pearlWorthHook.isAvailable()) {
            double p = pearlWorthHook.getPrice(material);
            if (p >= 0) return p;
        }
        return priceCache.getOrDefault(material, -1.0);
    }

    // ─── Prices file ─────────────────────────────────────────────────────────

    public void loadPricesFromFile() {
        plugin.saveResource("prices.yml", false);
        File priceFile = new File(plugin.getDataFolder(), "prices.yml");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(priceFile);
        priceCache.clear();

        var section = cfg.getConfigurationSection("items");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            try {
                Material mat = Material.valueOf(key.toUpperCase());
                double price = section.getDouble(key, -1);
                if (price >= 0) priceCache.put(mat, price);
            } catch (IllegalArgumentException ignored) {}
        }
        plugin.getLogger().info("[TurtleAutoSell] Đã tải " + priceCache.size() + " giá từ prices.yml");
    }

    // ─── Player data ─────────────────────────────────────────────────────────

    @Override
    public PlayerSellData getData(UUID uuid) {
        return cache.computeIfAbsent(uuid, PlayerSellDataImpl::new);
    }

    @Override
    public void loadData(Player player) {
        UUID uuid = player.getUniqueId();
        File file = new File(dataFolder, uuid + ".yml");
        PlayerSellDataImpl data = new PlayerSellDataImpl(uuid);

        if (file.exists()) {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            try {
                data.setMode(SellMode.valueOf(cfg.getString("mode", "BLACKLIST")));
            } catch (IllegalArgumentException e) {
                data.setMode(SellMode.BLACKLIST);
            }
            for (String name : cfg.getStringList("items")) {
                try {
                    Material mat = Material.valueOf(name);
                    if (mat.isItem() && !mat.isAir()) data.getItems().add(mat);
                } catch (IllegalArgumentException ignored) {}
            }
        }
        cache.put(uuid, data);
    }

    @Override
    public void saveData(Player player) {
        UUID uuid = player.getUniqueId();
        PlayerSellData data = cache.remove(uuid);
        if (data != null) writeToFile(uuid, data);
    }

    @Override
    public void saveAll() {
        cache.forEach(this::writeToFile);
        cache.clear();
    }

    private void writeToFile(UUID uuid, PlayerSellData data) {
        File file = new File(dataFolder, uuid + ".yml");
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("mode", data.getMode().name());
        cfg.set("items", data.getItems().stream().map(Enum::name).toList());
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Lỗi lưu dữ liệu " + uuid + ": " + e.getMessage());
        }
    }
}
