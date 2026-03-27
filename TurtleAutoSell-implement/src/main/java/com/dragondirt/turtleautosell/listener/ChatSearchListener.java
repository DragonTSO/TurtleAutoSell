package com.dragondirt.turtleautosell.listener;

import com.dragondirt.turtleautosell.api.AutoSellManager;
import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.gui.AutoSellGUI;
import com.dragondirt.turtleautosell.gui.SearchSession;
import com.dragondirt.turtleautosell.manager.MessageManager;
import com.dragondirt.turtleautosell.util.FoliaUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class ChatSearchListener implements Listener {

    private final AutoSellManager manager;
    private final SearchSession session;
    private final JavaPlugin plugin;
    private final MessageManager msg;

    public ChatSearchListener(AutoSellManager manager, SearchSession session,
                              JavaPlugin plugin, MessageManager msg) {
        this.manager = manager;
        this.session = session;
        this.plugin  = plugin;
        this.msg     = msg;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!session.isAwaiting(player.getUniqueId())) return;

        event.setCancelled(true);
        String input = event.getMessage().trim();

        // Use FoliaUtils instead of Bukkit scheduler (Folia/Canvas compat)
        FoliaUtils.runForEntity(plugin, player, () -> {
            session.applySearch(player.getUniqueId(), input);
            PlayerSellData data = manager.getData(player.getUniqueId());
            String filter = session.getFilter(player.getUniqueId());
            AutoSellGUI.open(player, data, 0, filter);
        });
    }
}
