package com.dragondirt.turtleautosell.api;

public enum SellMode {

    /**
     * Items in the list will be auto-sold. Everything else is kept.
     */
    BLACKLIST,

    /**
     * Items in the list will be kept. Everything else is auto-sold.
     */
    WHITELIST;

    public SellMode toggle() {
        return this == BLACKLIST ? WHITELIST : BLACKLIST;
    }

    public String displayName() {
        return this == BLACKLIST ? "§cBlacklist" : "§aWhitelist";
    }
}
