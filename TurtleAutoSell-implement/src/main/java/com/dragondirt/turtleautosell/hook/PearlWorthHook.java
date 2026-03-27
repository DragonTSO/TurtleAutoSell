package com.dragondirt.turtleautosell.hook;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Soft-depend hook for PearlWorth plugin.
 * Uses reflection so TurtleAutoSell compiles even without PearlWorth on classpath.
 *
 * PearlWorth API pattern (assumed from common MineTurtle conventions):
 *   Plugin pearlWorth = Bukkit.getPluginManager().getPlugin("PearlWorth");
 *   Object api = pearlWorth;   // plugin itself is the API entry point
 *   Method getPrice = api.getClass().getMethod("getPrice", Material.class);
 *   double price = (double) getPrice.invoke(api, material);
 *
 * If PearlWorth changes its API, only this class needs updating.
 */
public class PearlWorthHook {

    private static final String PLUGIN_NAME = "PearlWorth";

    private final Plugin pearlWorth;
    private Method getPriceMethod;
    private final boolean available;

    public PearlWorthHook() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        boolean ok = false;

        if (plugin != null && plugin.isEnabled()) {
            this.pearlWorth = plugin;
            // Try to locate the price method — common naming conventions
            for (String methodName : new String[]{"getPrice", "getSellPrice", "getWorth", "getItemPrice"}) {
                try {
                    this.getPriceMethod = plugin.getClass().getMethod(methodName, Material.class);
                    ok = true;
                    Bukkit.getLogger().info("[TurtleAutoSell] Hooked vào PearlWorth (method: " + methodName + ")");
                    break;
                } catch (NoSuchMethodException ignored) {}
            }

            if (!ok) {
                // Try searching all public methods that take Material and return double
                for (Method m : plugin.getClass().getMethods()) {
                    if (m.getReturnType() == double.class
                            && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == Material.class) {
                        this.getPriceMethod = m;
                        ok = true;
                        Bukkit.getLogger().info("[TurtleAutoSell] Hooked vào PearlWorth (method: " + m.getName() + ")");
                        break;
                    }
                }
            }

            if (!ok) {
                Bukkit.getLogger().warning("[TurtleAutoSell] Tìm thấy PearlWorth nhưng không tìm được method lấy giá. Dùng prices.yml.");
            }
        } else {
            this.pearlWorth = null;
            Bukkit.getLogger().info("[TurtleAutoSell] PearlWorth không có mặt — dùng prices.yml.");
        }

        this.available = ok;
    }

    public boolean isAvailable() {
        return available;
    }

    /**
     * Get sell price from PearlWorth for the given material.
     * Returns -1 if not available or material has no price.
     */
    public double getPrice(Material material) {
        if (!available || getPriceMethod == null) return -1;
        try {
            Object result = getPriceMethod.invoke(pearlWorth, material);
            if (result instanceof Number n) return n.doubleValue();
        } catch (Exception e) {
            // Silently ignore — fall back to prices.yml
        }
        return -1;
    }
}
