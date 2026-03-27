package com.dragondirt.turtleautosell.impl;

import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.api.SellMode;
import lombok.Getter;
import org.bukkit.Material;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Getter
public class PlayerSellDataImpl implements PlayerSellData {

    private final UUID owner;
    private SellMode mode;
    private final Set<Material> items;

    public PlayerSellDataImpl(UUID owner) {
        this.owner = owner;
        this.mode = SellMode.BLACKLIST;
        this.items = EnumSet.noneOf(Material.class);
    }

    @Override
    public void setMode(SellMode mode) {
        this.mode = mode;
    }

    @Override
    public void toggleItem(Material material) {
        if (items.contains(material)) {
            items.remove(material);
        } else {
            items.add(material);
        }
    }

    @Override
    public boolean hasItem(Material material) {
        return items.contains(material);
    }
}
