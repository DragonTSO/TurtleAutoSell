package com.dragondirt.turtleautosell.api;

import org.bukkit.Material;

import java.util.Set;
import java.util.UUID;

public interface PlayerSellData {

    UUID getOwner();

    SellMode getMode();

    void setMode(SellMode mode);

    Set<Material> getItems();

    /**
     * If the material is already in the set, remove it; otherwise add it.
     */
    void toggleItem(Material material);

    boolean hasItem(Material material);

    /**
     * Returns true when this item should be auto-sold based on the current mode & list.
     * BLACKLIST: item is in the list → sell
     * WHITELIST: item is NOT in the list → sell
     */
    default boolean shouldSell(Material material) {
        return switch (getMode()) {
            case BLACKLIST -> hasItem(material);
            case WHITELIST -> !hasItem(material);
        };
    }
}
