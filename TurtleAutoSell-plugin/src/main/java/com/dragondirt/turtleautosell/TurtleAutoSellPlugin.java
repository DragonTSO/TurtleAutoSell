package com.dragondirt.turtleautosell;

import com.dragondirt.turtleautosell.core.TurtleAutoSellCore;

import org.bukkit.plugin.java.JavaPlugin;

public class TurtleAutoSellPlugin extends JavaPlugin {

    private TurtleAutoSellCore core;

    @Override
    public void onEnable() {
        core = new TurtleAutoSellCore(this);
        core.onEnable();
    }

    @Override
    public void onDisable() {
        if (core != null) {
            core.onDisable();
        }
    }

}
