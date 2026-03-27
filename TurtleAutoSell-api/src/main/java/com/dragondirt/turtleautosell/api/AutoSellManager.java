package com.dragondirt.turtleautosell.api;

import org.bukkit.entity.Player;

import java.util.UUID;

public interface AutoSellManager {

    /**
     * Get (or create) the sell data for a given player UUID.
     */
    PlayerSellData getData(UUID uuid);

    /**
     * Load player data from disk (called on join).
     */
    void loadData(Player player);

    /**
     * Save player data to disk (called on quit).
     */
    void saveData(Player player);

    /**
     * Save all cached player data (called on plugin disable).
     */
    void saveAll();
}
