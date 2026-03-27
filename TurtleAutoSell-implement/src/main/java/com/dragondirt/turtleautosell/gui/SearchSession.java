package com.dragondirt.turtleautosell.gui;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks players currently in "search mode" (waiting for chat input).
 * Also stores the active search filter per player so the GUI can be filtered.
 */
public class SearchSession {

    private final Map<UUID, String> activeFilter = new HashMap<>();   // current search string
    private final Map<UUID, Long>   awaitingInput = new HashMap<>();  // timestamp when search triggered

    private static final long TIMEOUT_MS = 30_000; // 30s timeout

    /** Mark a player as waiting for search input. */
    public void startSearch(UUID uuid) {
        awaitingInput.put(uuid, System.currentTimeMillis());
    }

    /** Returns true if player is waiting to type a search term. */
    public boolean isAwaiting(UUID uuid) {
        Long ts = awaitingInput.get(uuid);
        if (ts == null) return false;
        if (System.currentTimeMillis() - ts > TIMEOUT_MS) {
            awaitingInput.remove(uuid);
            return false;
        }
        return true;
    }

    /** Apply the search filter and stop waiting. */
    public void applySearch(UUID uuid, String filter) {
        awaitingInput.remove(uuid);
        if (filter == null || filter.isBlank()) {
            activeFilter.remove(uuid);
        } else {
            activeFilter.put(uuid, filter.toUpperCase().replace(" ", "_"));
        }
    }

    /** Clear search filter. */
    public void clearSearch(UUID uuid) {
        awaitingInput.remove(uuid);
        activeFilter.remove(uuid);
    }

    /** Get current filter string (or null if none). */
    public String getFilter(UUID uuid) {
        return activeFilter.get(uuid);
    }

    /** Return true if player has an active filter. */
    public boolean hasFilter(UUID uuid) {
        return activeFilter.containsKey(uuid);
    }
}
