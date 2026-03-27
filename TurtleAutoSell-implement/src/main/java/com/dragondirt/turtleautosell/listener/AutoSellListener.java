package com.dragondirt.turtleautosell.listener;

import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.gui.AutoSellGUI;
import com.dragondirt.turtleautosell.impl.AutoSellManagerImpl;
import com.dragondirt.turtleautosell.manager.MessageManager;
import com.dragondirt.turtleautosell.util.FoliaUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class AutoSellListener implements Listener {

    private final AutoSellManagerImpl manager;
    private final Economy economy;
    private final JavaPlugin plugin;
    private final MessageManager msg;

    public AutoSellListener(AutoSellManagerImpl manager, Economy economy,
                            JavaPlugin plugin, MessageManager msg) {
        this.manager  = manager;
        this.economy  = economy;
        this.plugin   = plugin;
        this.msg      = msg;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        Item itemEntity = event.getItem();
        ItemStack stack = itemEntity.getItemStack().clone();
        Material mat = stack.getType();
        if (mat.isAir()) return;

        PlayerSellData data = manager.getData(player.getUniqueId());
        if (!data.shouldSell(mat)) return;

        double pricePerItem = manager.getPrice(mat);
        if (pricePerItem < 0) return;

        event.setCancelled(true);

        double multiplier = plugin.getConfig().getDouble("sell-multiplier", 1.0);
        final double total = pricePerItem * stack.getAmount() * multiplier;

        FoliaUtils.runForEntity(plugin, player, () -> {
            economy.depositPlayer(player, total);
            if (!itemEntity.isDead()) itemEntity.remove();

            msg.sendActionBar(player, "sold",
                    "{amount}", String.valueOf(stack.getAmount()),
                    "{item}", AutoSellGUI.formatName(mat),
                    "{price}", String.format("%.2f", total));
        });
    }
}
