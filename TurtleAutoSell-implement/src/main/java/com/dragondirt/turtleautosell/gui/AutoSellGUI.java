package com.dragondirt.turtleautosell.gui;

import com.dragondirt.turtleautosell.api.PlayerSellData;
import com.dragondirt.turtleautosell.api.SellMode;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class AutoSellGUI {

    private static final int ITEM_SLOTS = 45;
    private static final int INV_SIZE   = 54;

    // Navigation bar slots (row 6: 45-53)
    public static final int SLOT_PREV   = 45;
    public static final int SLOT_SEARCH = 46;
    public static final int SLOT_CLOSE  = 47;
    public static final int SLOT_MODE   = 49;
    public static final int SLOT_LIST   = 51;
    public static final int SLOT_NEXT   = 53;

    // GUI title prefixes
    public static final String TITLE_MAIN   = "§8[AutoSell] §7Trang ";
    public static final String TITLE_SEARCH = "§8[AutoSell] §eSearch: ";
    public static final String TITLE_LIST   = "§8[AutoSell] §bDanh sách của bạn";

    /** All sellable vanilla materials sorted. */
    private static final List<Material> ALL_ITEMS = new ArrayList<>();

    static {
        for (Material m : Material.values()) {
            if (m.isItem() && !m.isAir() && !m.name().startsWith("LEGACY_"))
                ALL_ITEMS.add(m);
        }
        ALL_ITEMS.sort((a, b) -> a.name().compareTo(b.name()));
    }

    // ─── Open: main paged view ────────────────────────────────────────────────

    public static void open(Player player, PlayerSellData data, int page) {
        open(player, data, page, null);
    }

    public static void open(Player player, PlayerSellData data, int page, String filter) {
        List<Material> items = filter == null || filter.isBlank()
                ? ALL_ITEMS
                : ALL_ITEMS.stream()
                           .filter(m -> m.name().contains(filter.toUpperCase()))
                           .collect(Collectors.toList());

        int totalPages = Math.max(1, (int) Math.ceil((double) items.size() / ITEM_SLOTS));
        page = Math.max(0, Math.min(page, totalPages - 1));

        String rawTitle = filter != null && !filter.isBlank()
                ? TITLE_SEARCH + filter.toLowerCase() + " §7(" + (page + 1) + "/" + totalPages + ")"
                : TITLE_MAIN + (page + 1) + "/" + totalPages;

        Inventory inv = Bukkit.createInventory(null, INV_SIZE, rawTitle);
        fillItems(inv, items, data, page);
        fillNavBar(inv, data, page, totalPages, filter);
        player.openInventory(inv);
    }

    // ─── Open: my-list view ───────────────────────────────────────────────────

    public static void openList(Player player, PlayerSellData data) {
        Inventory inv = Bukkit.createInventory(null, INV_SIZE, TITLE_LIST);

        List<Material> userItems = new ArrayList<>(data.getItems());
        userItems.sort((a, b) -> a.name().compareTo(b.name()));

        for (int i = 0; i < Math.min(userItems.size(), ITEM_SLOTS); i++) {
            Material mat = userItems.get(i);
            inv.setItem(i, buildListItem(mat));
        }

        // Fill empty slots
        ItemStack filler = buildFiller();
        for (int i = userItems.size(); i < ITEM_SLOTS; i++) inv.setItem(i, filler);

        // Nav bar: only Back and Close
        for (int s = 45; s < 54; s++) inv.setItem(s, filler);
        inv.setItem(SLOT_PREV, buildNav(Material.ARROW, "§e§l« Quay lại", "§7Trở về danh sách item"));
        inv.setItem(SLOT_CLOSE, buildNav(Material.BARRIER, "§c§lĐóng", "§7Đóng GUI"));
        inv.setItem(49, buildListHeader(data));

        player.openInventory(inv);
    }

    // ─── Title parsing ────────────────────────────────────────────────────────

    /** Returns page (0-indexed) if title is a main/search GUI, else -1. */
    public static int getPageFromTitle(String title) {
        try {
            if (title.startsWith(TITLE_MAIN)) {
                String[] p = title.substring(TITLE_MAIN.length()).split("/");
                return Integer.parseInt(p[0]) - 1;
            }
            if (title.startsWith(TITLE_SEARCH)) {
                // format: TITLE_SEARCH + filter + " §7(page/total)"
                int open = title.lastIndexOf('(');
                int slash = title.lastIndexOf('/');
                if (open > 0 && slash > open) {
                    return Integer.parseInt(title.substring(open + 1, slash)) - 1;
                }
            }
        } catch (Exception ignored) {}
        return -1;
    }

    /** Extract filter from a search GUI title. */
    public static String getFilterFromTitle(String title) {
        if (!title.startsWith(TITLE_SEARCH)) return null;
        String after = title.substring(TITLE_SEARCH.length());
        int spaceIdx = after.lastIndexOf(" §7(");
        if (spaceIdx < 0) return null;
        return after.substring(0, spaceIdx);
    }

    public static boolean isListTitle(String title) {
        return title.equals(TITLE_LIST);
    }

    public static Material getMaterialAt(List<Material> items, int page, int slot) {
        int index = page * ITEM_SLOTS + slot;
        if (index < 0 || index >= items.size()) return null;
        return items.get(index);
    }

    public static List<Material> getFilteredItems(String filter) {
        if (filter == null || filter.isBlank()) return ALL_ITEMS;
        String f = filter.toUpperCase();
        return ALL_ITEMS.stream().filter(m -> m.name().contains(f)).collect(Collectors.toList());
    }

    public static int getTotalPages(String filter) {
        return Math.max(1, (int) Math.ceil((double) getFilteredItems(filter).size() / ITEM_SLOTS));
    }

    // ─── Internal helpers ─────────────────────────────────────────────────────

    private static void fillItems(Inventory inv, List<Material> items,
                                  PlayerSellData data, int page) {
        int start = page * ITEM_SLOTS;
        int end   = Math.min(start + ITEM_SLOTS, items.size());
        for (int i = start; i < end; i++)
            inv.setItem(i - start, buildItem(items.get(i), data.hasItem(items.get(i))));
        ItemStack filler = buildFiller();
        for (int i = (end - start); i < ITEM_SLOTS; i++) inv.setItem(i, filler);
    }

    private static void fillNavBar(Inventory inv, PlayerSellData data,
                                   int page, int totalPages, String filter) {
        ItemStack filler = buildFiller();
        for (int s = 45; s < 54; s++) inv.setItem(s, filler);

        inv.setItem(SLOT_PREV,   buildNav(Material.ARROW,   "§e§l« Trang trước",
                page > 0 ? "§7Nhấp để quay lại" : "§8Đây là trang đầu"));
        inv.setItem(SLOT_NEXT,   buildNav(Material.ARROW,   "§e§lTrang tiếp »",
                page < totalPages - 1 ? "§7Nhấp để tiếp tục" : "§8Đây là trang cuối"));
        inv.setItem(SLOT_MODE,   buildModeItem(data.getMode()));
        inv.setItem(SLOT_CLOSE,  buildNav(Material.BARRIER, "§c§lĐóng", "§7Đóng GUI"));

        // Search button
        String searchLore = filter != null && !filter.isBlank()
                ? "§7Filter: §e" + filter + "\n§cNhấp để xoá filter"
                : "§7Nhấp rồi gõ tên item vào chat";
        inv.setItem(SLOT_SEARCH, buildNav(Material.COMPASS, "§b§lTìm kiếm 🔍", searchLore));

        // My list button
        int count = data.getItems().size();
        inv.setItem(SLOT_LIST, buildNav(Material.BOOK,
                "§a§lDanh sách của tôi",
                "§7Đã thêm §e" + count + " §7item\n§7Nhấp để xem và xoá"));
    }

    // ─── Item builders ────────────────────────────────────────────────────────

    private static ItemStack buildItem(Material mat, boolean selected) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (selected) {
            meta.setDisplayName("§a§l✔ " + formatName(mat));
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.setLore(List.of("§7Nhấp để §c§lxóa§7 khỏi danh sách"));
        } else {
            meta.setDisplayName("§f" + formatName(mat));
            meta.setLore(List.of("§7Nhấp để §a§lthêm§7 vào danh sách"));
        }
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack buildListItem(Material mat) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§c§l✖ " + formatName(mat));
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.setLore(List.of("§7Nhấp để §c§lxóa§7 khỏi danh sách"));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack buildListHeader(PlayerSellData data) {
        Material icon = data.getMode() == SellMode.BLACKLIST ? Material.RED_WOOL : Material.GREEN_WOOL;
        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§e§lChế độ: " + data.getMode().displayName());
            meta.setLore(List.of("§7Items bên trên là danh sách hiện tại"));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack buildModeItem(SellMode mode) {
        Material icon = mode == SellMode.BLACKLIST ? Material.RED_WOOL : Material.GREEN_WOOL;
        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§e§lChế độ: " + mode.displayName());
            List<String> lore = new ArrayList<>();
            lore.add("");
            if (mode == SellMode.BLACKLIST) {
                lore.add("§c► Blacklist§7: Item trong list → §cbán tự động");
                lore.add("§8  Whitelist§7: Item trong list → giữ lại");
            } else {
                lore.add("§8  Blacklist§7: Item trong list → bán tự động");
                lore.add("§a► Whitelist§7: Item trong list → §agiữ lại");
            }
            lore.add("");
            lore.add("§7Nhấp để §echuyển đổi");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack buildNav(Material mat, String name, String lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore.split("\n")));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack buildFiller() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }

    public static String formatName(Material mat) {
        StringBuilder sb = new StringBuilder();
        for (String w : mat.name().split("_")) {
            if (!w.isEmpty())
                sb.append(Character.toUpperCase(w.charAt(0)))
                  .append(w.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }
}
