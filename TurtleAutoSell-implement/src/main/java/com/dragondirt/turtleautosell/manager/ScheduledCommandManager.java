package com.dragondirt.turtleautosell.manager;

import com.dragondirt.turtleautosell.util.FoliaUtils;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.logging.Level;

/**
 * Enhanced scheduled commands with:
 *  - warnings: map of seconds → list of commands to run at that moment
 *  - countdown: actionbar countdown in the last N seconds
 *  - bossbar: progress bar
 *  - commands: main commands run when countdown reaches 0
 *
 * Config:
 * scheduled-commands:
 *   tasks:
 *     task1:
 *       interval: 300
 *       countdown: 10
 *       warnings:
 *         60:
 *           - "broadcast &eCòn 60 giây!"
 *         30:
 *           - "broadcast &cCòn 30 giây!"
 *       bossbar:
 *         enabled: true
 *         title: "&e&lAutoSell &7- &f{time}s"
 *         color: YELLOW
 *         style: SOLID
 *       commands:
 *         - "broadcast &aDone!"
 */
public class ScheduledCommandManager {

    private final JavaPlugin plugin;
    private final List<TaskRunner> runners = new ArrayList<>();
    private int tickTaskId = -1;

    public ScheduledCommandManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();

        ConfigurationSection root = plugin.getConfig().getConfigurationSection("scheduled-commands");
        if (root == null || !root.getBoolean("enabled", true)) {
            plugin.getLogger().info("[TurtleAutoSell] Scheduled commands disabled.");
            return;
        }

        ConfigurationSection tasks = root.getConfigurationSection("tasks");
        if (tasks == null) return;

        for (String taskName : tasks.getKeys(false)) {
            ConfigurationSection sec = tasks.getConfigurationSection(taskName);
            if (sec == null) continue;

            long intervalSec = sec.getLong("interval", 60);
            List<String> commands = sec.getStringList("commands");
            if (commands.isEmpty()) continue;

            int countdown = sec.getInt("countdown", 10);
            List<String> countdownCommands = sec.getStringList("countdown-commands");
            List<String> postCommands = sec.getStringList("post-commands");

            // Parse warnings: map of seconds → command list
            Map<Integer, List<String>> warningMap = new LinkedHashMap<>();
            ConfigurationSection warnSec = sec.getConfigurationSection("warnings");
            if (warnSec != null) {
                for (String key : warnSec.getKeys(false)) {
                    try {
                        int seconds = Integer.parseInt(key);
                        List<String> warnCmds = warnSec.getStringList(key);
                        if (!warnCmds.isEmpty()) warningMap.put(seconds, warnCmds);
                    } catch (NumberFormatException ignored) {}
                }
            }

            // BossBar
            boolean bossbarEnabled = false;
            String bossbarTitle = "&e&lAutoSell &7- Lệnh tiếp theo trong &f{time}s";
            BarColor barColor = BarColor.YELLOW;
            BarStyle barStyle = BarStyle.SOLID;

            ConfigurationSection bbSec = sec.getConfigurationSection("bossbar");
            if (bbSec != null) {
                bossbarEnabled = bbSec.getBoolean("enabled", false);
                bossbarTitle = bbSec.getString("title", bossbarTitle);
                try { barColor = BarColor.valueOf(bbSec.getString("color", "YELLOW").toUpperCase()); }
                catch (Exception ignored) {}
                try { barStyle = BarStyle.valueOf(bbSec.getString("style", "SOLID").toUpperCase()); }
                catch (Exception ignored) {}
            }

            TaskRunner runner = new TaskRunner(taskName, (int) intervalSec, commands,
                    warningMap, countdown, countdownCommands, postCommands,
                    bossbarEnabled, bossbarTitle, barColor, barStyle);
            runners.add(runner);

            plugin.getLogger().info("[TurtleAutoSell] Task '" + taskName
                    + "' mỗi " + intervalSec + "s, countdown=" + countdown
                    + "s, warnings=" + warningMap.keySet() + ", bossbar=" + bossbarEnabled);
        }

        if (runners.isEmpty()) return;

        if (FoliaUtils.isFolia()) {
            startFoliaTick();
        } else {
            tickTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::tick, 20L, 20L);
        }

        plugin.getLogger().info("[TurtleAutoSell] " + runners.size() + " scheduled task(s) đã kích hoạt.");
    }

    public void stop() {
        if (tickTaskId != -1) {
            Bukkit.getScheduler().cancelTask(tickTaskId);
            tickTaskId = -1;
        }
        for (TaskRunner r : runners) r.cleanup();
        runners.clear();
    }

    private void tick() {
        for (TaskRunner r : runners) r.tick();
    }

    private void startFoliaTick() {
        try {
            Object globalScheduler = Bukkit.getServer().getClass()
                    .getMethod("getGlobalRegionScheduler")
                    .invoke(Bukkit.getServer());
            globalScheduler.getClass()
                    .getMethod("runAtFixedRate",
                            org.bukkit.plugin.Plugin.class,
                            java.util.function.Consumer.class,
                            long.class, long.class)
                    .invoke(globalScheduler, plugin,
                            (java.util.function.Consumer<Object>) t -> tick(),
                            20L, 20L);
        } catch (Exception e) {
            tickTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::tick, 20L, 20L);
        }
    }

    // ─── Inner TaskRunner ─────────────────────────────────────────────────────

    private class TaskRunner {
        final String name;
        final int intervalSec;
        final List<String> commands;
        final Map<Integer, List<String>> warningMap;
        final int countdownStart;
        final List<String> countdownCommands;
        final List<String> postCommands;
        final boolean bossbarEnabled;
        final String bossbarTitleTemplate;
        final BarColor barColor;
        final BarStyle barStyle;

        int remaining;
        long lastTickTime; // real-time tracking
        BossBar bossBar;

        TaskRunner(String name, int intervalSec, List<String> commands,
                   Map<Integer, List<String>> warningMap, int countdownStart,
                   List<String> countdownCommands, List<String> postCommands,
                   boolean bossbarEnabled, String bossbarTitle,
                   BarColor barColor, BarStyle barStyle) {
            this.name = name;
            this.intervalSec = intervalSec;
            this.commands = commands;
            this.warningMap = warningMap;
            this.countdownStart = countdownStart;
            this.countdownCommands = countdownCommands;
            this.postCommands = postCommands;
            this.bossbarEnabled = bossbarEnabled;
            this.bossbarTitleTemplate = bossbarTitle;
            this.barColor = barColor;
            this.barStyle = barStyle;
            this.remaining = intervalSec;
            this.lastTickTime = System.currentTimeMillis();

            if (bossbarEnabled) {
                String title = colorize(bossbarTitle.replace("{time}", String.valueOf(remaining)));
                bossBar = Bukkit.createBossBar(title, barColor, barStyle);
                bossBar.setVisible(true);
                for (Player p : Bukkit.getOnlinePlayers()) bossBar.addPlayer(p);
            }
        }

        void tick() {
            // Use real-time: only fire when 1 real second has elapsed
            long now = System.currentTimeMillis();
            long elapsed = now - lastTickTime;
            if (elapsed < 1000L) return; // not yet 1 second
            lastTickTime = now;

            remaining--;

            // Update bossbar
            if (bossbarEnabled && bossBar != null) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!bossBar.getPlayers().contains(p)) bossBar.addPlayer(p);
                }
                String title = colorize(bossbarTitleTemplate.replace("{time}", String.valueOf(Math.max(0, remaining))));
                bossBar.setTitle(title);
                bossBar.setProgress(Math.max(0.0, Math.min(1.0, (double) remaining / intervalSec)));
            }

            // Warning commands
            List<String> warnCmds = warningMap.get(remaining);
            if (warnCmds != null) {
                for (String cmd : warnCmds) {
                    try {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING,
                                "[TurtleAutoSell] Lỗi warning cmd '" + cmd + "' task '" + name + "'", e);
                    }
                }
            }

            // Countdown: actionbar + countdown-commands
            if (remaining >= 0 && remaining <= countdownStart) {
                String msg = colorize("&8[&6AutoSell&8] &c&l" + remaining + "s");
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.spigot().sendMessage(
                            net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                            net.md_5.bungee.api.chat.TextComponent.fromLegacyText(msg));
                }
                for (String cmd : countdownCommands) {
                    try {
                        String replaced = cmd.replace("{time}", String.valueOf(remaining));
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), replaced);
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING,
                                "[TurtleAutoSell] Lỗi countdown cmd '" + cmd + "' task '" + name + "'", e);
                    }
                }
            }

            // Execute main commands at 0
            if (remaining <= 0) {
                for (String cmd : commands) {
                    try {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING,
                                "[TurtleAutoSell] Lỗi cmd '" + cmd + "' task '" + name + "'", e);
                    }
                }
                for (String cmd : postCommands) {
                    try {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING,
                                "[TurtleAutoSell] Lỗi post-cmd '" + cmd + "' task '" + name + "'", e);
                    }
                }
                remaining = intervalSec;
            }
        }

        void cleanup() {
            if (bossBar != null) {
                bossBar.removeAll();
                bossBar.setVisible(false);
            }
        }

        private String colorize(String text) {
            return text.replace("&", "§");
        }
    }
}
