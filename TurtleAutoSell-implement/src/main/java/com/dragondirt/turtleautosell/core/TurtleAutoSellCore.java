package com.dragondirt.turtleautosell.core;

import com.dragondirt.turtleautosell.command.AutoSellCommand;
import com.dragondirt.turtleautosell.gui.SearchSession;
import com.dragondirt.turtleautosell.hook.PearlWorthHook;
import com.dragondirt.turtleautosell.impl.AutoSellManagerImpl;
import com.dragondirt.turtleautosell.listener.AutoSellListener;
import com.dragondirt.turtleautosell.listener.ChatSearchListener;
import com.dragondirt.turtleautosell.listener.GUIListener;
import com.dragondirt.turtleautosell.listener.PlayerDataListener;
import com.dragondirt.turtleautosell.manager.MessageManager;
import com.dragondirt.turtleautosell.manager.ScheduledCommandManager;
import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

@Getter
public class TurtleAutoSellCore {

    private final JavaPlugin plugin;
    private AutoSellManagerImpl sellManager;
    private ScheduledCommandManager scheduledCommandManager;
    private MessageManager messageManager;
    private Economy economy;

    public TurtleAutoSellCore(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void onEnable() {
        plugin.saveDefaultConfig();

        if (!setupEconomy()) {
            plugin.getLogger().severe("Vault/Economy không tìm thấy! Plugin sẽ tắt.");
            Bukkit.getPluginManager().disablePlugin(plugin);
            return;
        }

        messageManager = new MessageManager(plugin);
        sellManager = new AutoSellManagerImpl(plugin);

        PearlWorthHook hook = new PearlWorthHook();
        sellManager.setPearlWorthHook(hook);

        SearchSession searchSession = new SearchSession();

        Bukkit.getPluginManager().registerEvents(new PlayerDataListener(sellManager), plugin);
        Bukkit.getPluginManager().registerEvents(new GUIListener(sellManager, searchSession, messageManager), plugin);
        Bukkit.getPluginManager().registerEvents(new AutoSellListener(sellManager, economy, plugin, messageManager), plugin);
        Bukkit.getPluginManager().registerEvents(new ChatSearchListener(sellManager, searchSession, plugin, messageManager), plugin);

        AutoSellCommand cmd = new AutoSellCommand(sellManager, plugin, this, messageManager);
        var cmdObj = plugin.getCommand("autosell");
        if (cmdObj != null) {
            cmdObj.setExecutor(cmd);
            cmdObj.setTabCompleter(cmd);
        }

        scheduledCommandManager = new ScheduledCommandManager(plugin);
        scheduledCommandManager.start();

        Bukkit.getOnlinePlayers().forEach(sellManager::loadData);
        plugin.getLogger().info("TurtleAutoSell đã khởi động thành công!");
    }

    public void onDisable() {
        if (scheduledCommandManager != null) scheduledCommandManager.stop();
        if (sellManager != null) sellManager.saveAll();
    }

    public void reload() {
        plugin.reloadConfig();
        if (messageManager != null) messageManager.load();
        if (sellManager != null) sellManager.loadPricesFromFile();
        if (scheduledCommandManager != null) scheduledCommandManager.start();
    }

    private boolean setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp =
                Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }
}
