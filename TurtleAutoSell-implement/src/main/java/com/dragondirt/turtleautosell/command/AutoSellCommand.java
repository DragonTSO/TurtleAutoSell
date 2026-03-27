package com.dragondirt.turtleautosell.command;

import com.dragondirt.turtleautosell.api.AutoSellManager;
import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.core.TurtleAutoSellCore;
import com.dragondirt.turtleautosell.gui.AutoSellGUI;
import com.dragondirt.turtleautosell.manager.MessageManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;

public class AutoSellCommand implements CommandExecutor, TabCompleter {

    private final AutoSellManager manager;
    private final JavaPlugin plugin;
    private final TurtleAutoSellCore core;
    private final MessageManager msg;

    public AutoSellCommand(AutoSellManager manager, JavaPlugin plugin,
                           TurtleAutoSellCore core, MessageManager msg) {
        this.manager = manager;
        this.plugin  = plugin;
        this.core    = core;
        this.msg     = msg;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("player-only"));
            return true;
        }

        if (args.length == 0) {
            PlayerSellData data = manager.getData(player.getUniqueId());
            AutoSellGUI.open(player, data, 0);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "mode" -> {
                PlayerSellData data = manager.getData(player.getUniqueId());
                data.setMode(data.getMode().toggle());
                msg.send(player, "mode-switched", "{mode}", data.getMode().displayName());
            }
            case "reload" -> {
                if (!player.hasPermission("turtleautosell.admin")) {
                    msg.send(player, "no-permission");
                    return true;
                }
                core.reload();
                msg.send(player, "reloaded");
            }
            default -> {
                msg.send(player, "help-header");
                msg.sendRaw(player, "help-open");
                msg.sendRaw(player, "help-mode");
                msg.sendRaw(player, "help-reload");
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return Arrays.asList("mode", "reload");
        return List.of();
    }
}
