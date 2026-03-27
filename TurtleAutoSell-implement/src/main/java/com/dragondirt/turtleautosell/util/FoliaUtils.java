package com.dragondirt.turtleautosell.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;

/**
 * Folia-compatible scheduler utility.
 * Uses reflection for Folia-specific APIs so the plugin compiles against plain Spigot API.
 *
 * On Folia:  Entity tasks → EntityScheduler.run()
 *            Global tasks → GlobalRegionScheduler.run()
 *            Async tasks  → AsyncScheduler.runNow()
 *
 * On Bukkit/Paper: falls back to BukkitScheduler.
 */
public final class FoliaUtils {

    private static final boolean FOLIA;

    // Cached reflection methods (resolved once at class-load)
    private static Method entityGetScheduler;      // Entity#getScheduler()
    private static Method entitySchedulerRun;      // EntityScheduler#run(Plugin, Consumer, Runnable)
    private static Method serverGetGlobalScheduler; // Server#getGlobalRegionScheduler()
    private static Method globalSchedulerRun;       // GlobalRegionScheduler#run(Plugin, Consumer)
    private static Method serverGetAsyncScheduler;  // Server#getAsyncScheduler()
    private static Method asyncSchedulerRunNow;     // AsyncScheduler#runNow(Plugin, Consumer)

    static {
        boolean folia = false;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            folia = true;

            // EntityScheduler
            entityGetScheduler     = Entity.class.getMethod("getScheduler");
            Class<?> entitySched   = Class.forName("io.papermc.paper.threadedregions.scheduler.EntityScheduler");
            entitySchedulerRun     = entitySched.getMethod("run",
                    org.bukkit.plugin.Plugin.class,
                    java.util.function.Consumer.class, Runnable.class);

            // GlobalRegionScheduler
            serverGetGlobalScheduler = org.bukkit.Server.class.getMethod("getGlobalRegionScheduler");
            Class<?> globalSched     = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
            globalSchedulerRun       = globalSched.getMethod("run",
                    org.bukkit.plugin.Plugin.class,
                    java.util.function.Consumer.class);

            // AsyncScheduler
            serverGetAsyncScheduler = org.bukkit.Server.class.getMethod("getAsyncScheduler");
            Class<?> asyncSched     = Class.forName("io.papermc.paper.threadedregions.scheduler.AsyncScheduler");
            asyncSchedulerRunNow    = asyncSched.getMethod("runNow",
                    org.bukkit.plugin.Plugin.class,
                    java.util.function.Consumer.class);

        } catch (Exception ignored) {
            // Not Folia — methods stay null, will use Bukkit fallbacks
        }
        FOLIA = folia;
    }

    private FoliaUtils() {}

    public static boolean isFolia() {
        return FOLIA;
    }

    /**
     * Run a task on the given entity's region scheduler (Folia)
     * or on the main thread (Bukkit/Paper).
     */
    public static void runForEntity(JavaPlugin plugin, Entity entity, Runnable task) {
        if (FOLIA && entityGetScheduler != null) {
            try {
                Object sched = entityGetScheduler.invoke(entity);
                entitySchedulerRun.invoke(sched, plugin,
                        (java.util.function.Consumer<Object>) t -> task.run(), (Runnable) null);
                return;
            } catch (Exception ignored) {}
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    /**
     * Run a task on the global region scheduler (Folia) or main thread (Bukkit/Paper).
     */
    public static void runGlobal(JavaPlugin plugin, Runnable task) {
        if (FOLIA && serverGetGlobalScheduler != null) {
            try {
                Object sched = serverGetGlobalScheduler.invoke(Bukkit.getServer());
                globalSchedulerRun.invoke(sched, plugin,
                        (java.util.function.Consumer<Object>) t -> task.run());
                return;
            } catch (Exception ignored) {}
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    /**
     * Run a task asynchronously (Folia AsyncScheduler or BukkitScheduler async).
     */
    public static void runAsync(JavaPlugin plugin, Runnable task) {
        if (FOLIA && serverGetAsyncScheduler != null) {
            try {
                Object sched = serverGetAsyncScheduler.invoke(Bukkit.getServer());
                asyncSchedulerRunNow.invoke(sched, plugin,
                        (java.util.function.Consumer<Object>) t -> task.run());
                return;
            } catch (Exception ignored) {}
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }
}
