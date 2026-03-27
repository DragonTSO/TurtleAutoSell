package com.dragondirt.turtleautosell.listener;

import com.dragondirt.turtleautosell.api.AutoSellManager;
import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.gui.AutoSellGUI;
import com.dragondirt.turtleautosell.gui.SearchSession;
import com.dragondirt.turtleautosell.manager.MessageManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;

public class GUIListener implements Listener {

    private final AutoSellManager manager;
    private final SearchSession session;
    private final MessageManager msg;

    public GUIListener(AutoSellManager manager, SearchSession session, MessageManager msg) {
        this.manager = manager;
        this.session = session;
        this.msg     = msg;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();
        int slot = event.getRawSlot();

        // ── My List view ──
        if (AutoSellGUI.isListTitle(title)) {
            event.setCancelled(true);
            if (slot < 0 || slot >= 54) return;
            PlayerSellData data = manager.getData(player.getUniqueId());

            if (slot == AutoSellGUI.SLOT_PREV) {
                String filter = session.getFilter(player.getUniqueId());
                AutoSellGUI.open(player, data, 0, filter);
                return;
            }
            if (slot == AutoSellGUI.SLOT_CLOSE) {
                player.closeInventory();
                return;
            }
            if (slot < 45) {
                List<Material> userItems = data.getItems().stream().sorted().toList();
                if (slot < userItems.size()) {
                    Material mat = userItems.get(slot);
                    data.toggleItem(mat);
                    msg.send(player, "item-removed-list", "{item}", AutoSellGUI.formatName(mat));
                    AutoSellGUI.openList(player, data);
                }
            }
            return;
        }

        // ── Main / Search view ──
        int page = AutoSellGUI.getPageFromTitle(title);
        if (page < 0) return;

        event.setCancelled(true);
        if (slot < 0 || slot >= 54) return;

        PlayerSellData data  = manager.getData(player.getUniqueId());
        String filter        = AutoSellGUI.getFilterFromTitle(title);
        List<Material> items = AutoSellGUI.getFilteredItems(filter);
        int totalPages       = AutoSellGUI.getTotalPages(filter);

        if (slot == AutoSellGUI.SLOT_PREV) {
            if (page > 0) AutoSellGUI.open(player, data, page - 1, filter);
            return;
        }
        if (slot == AutoSellGUI.SLOT_NEXT) {
            if (page < totalPages - 1) AutoSellGUI.open(player, data, page + 1, filter);
            return;
        }
        if (slot == AutoSellGUI.SLOT_MODE) {
            data.setMode(data.getMode().toggle());
            msg.send(player, "mode-switched", "{mode}", data.getMode().displayName());
            AutoSellGUI.open(player, data, page, filter);
            return;
        }
        if (slot == AutoSellGUI.SLOT_CLOSE) {
            session.clearSearch(player.getUniqueId());
            player.closeInventory();
            return;
        }
        if (slot == AutoSellGUI.SLOT_SEARCH) {
            if (filter != null && !filter.isBlank()) {
                session.clearSearch(player.getUniqueId());
                AutoSellGUI.open(player, data, 0, null);
            } else {
                player.closeInventory();
                session.startSearch(player.getUniqueId());
                msg.send(player, "search-prompt");
            }
            return;
        }
        if (slot == AutoSellGUI.SLOT_LIST) {
            AutoSellGUI.openList(player, data);
            return;
        }

        // Item click
        if (slot < 45) {
            Material mat = AutoSellGUI.getMaterialAt(items, page, slot);
            if (mat == null) return;
            data.toggleItem(mat);
            String key = data.hasItem(mat) ? "item-added" : "item-removed";
            msg.send(player, key, "{item}", mat.name());
            AutoSellGUI.open(player, data, page, filter);
        }
    }
}
