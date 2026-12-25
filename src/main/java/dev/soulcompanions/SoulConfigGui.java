package dev.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class SoulConfigGui implements Listener {
    private static final String TITLE = "SoulCompanions Config";
    private static final int REFRESH_SLOT = 49;
    private final SoulCompanionsPlugin plugin;
    private final NamespacedKey actionKey;

    private record Setting(String path, Material material, String label, int slot, boolean toggle) { }

    private static final List<Setting> SETTINGS = List.of(
            new Setting("abilities.shift_f_enabled", Material.LIME_DYE, "SHIFT + F Enabled", 10, true),
            new Setting("abilities.alive_berserk_shift_f", Material.LIME_DYE, "Alive Berserk SHIFT + F", 11, true),
            new Setting("abilities.dead_summon_shift_f", Material.LIME_DYE, "Dead Summon SHIFT + F", 12, true),
            new Setting("abilities.reincarnated_summon_shift_f", Material.LIME_DYE, "Reincarnated Summon SHIFT + F", 13, true),
            new Setting("random_type_on_first_join", Material.LIME_DYE, "Random Type On First Join", 14, true),
            new Setting("lose_soul_on_natural_death", Material.LIME_DYE, "Lose Soul On Natural Death", 15, true),
            new Setting("max_mobs_dead", Material.ZOMBIE_HEAD, "Dead Max Mobs", 19, false),
            new Setting("max_mobs_reincarnated", Material.EGG, "Reincarnated Max Mobs", 20, false),
            new Setting("dead_summon_cooldown", Material.CLOCK, "Dead Summon Cooldown (seconds)", 21, false),
            new Setting("berserk_kills_needed", Material.DIAMOND_SWORD, "Berserk Kills Needed", 22, false),
            new Setting("berserk_strength_level", Material.POTION, "Berserk Strength Level", 23, false),
            new Setting("berserk_duration_seconds", Material.REDSTONE, "Berserk Duration (seconds)", 24, false),
            new Setting("berserk_cooldown_seconds", Material.CLOCK, "Berserk Cooldown (seconds)", 25, false),
            new Setting("companion_follow_distance", Material.LEAD, "Companion Follow Distance", 26, false)
    );

    public SoulConfigGui(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
        actionKey = new NamespacedKey(plugin, "config_action");
    }

    public void open(Player player) {
        ConfigHolder holder = new ConfigHolder();
        Inventory inventory = Bukkit.createInventory(holder, 54, TITLE);
        holder.inventory = inventory;
        for (Setting setting : SETTINGS) inventory.setItem(setting.slot(), createItem(setting));
        inventory.setItem(REFRESH_SLOT, refreshItem());
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof ConfigHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || !player.hasPermission("soulcompanions.admin")
                || event.getClickedInventory() != event.getView().getTopInventory()) return;

        int slot = event.getRawSlot();
        if (slot == REFRESH_SLOT) {
            plugin.saveConfig();
            plugin.reloadPluginConfig();
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_CHIME, 1, 1.2f);
            player.sendMessage("§aSoulCompanions refreshed! Changes applied without restart.");
            player.closeInventory();
            Bukkit.getScheduler().runTask(plugin, () -> open(player));
            return;
        }
        Setting setting = SETTINGS.stream().filter(candidate -> candidate.slot() == slot).findFirst().orElse(null);
        if (setting == null) return;
        if (setting.toggle()) {
            plugin.getConfig().set(setting.path(), !plugin.getConfig().getBoolean(setting.path()));
        } else {
            int current = plugin.getConfig().getInt(setting.path());
            int step = setting.path().equals("dead_summon_cooldown")
                    ? (event.isShiftClick() ? 10 : 1)
                    : setting.path().equals("berserk_cooldown_seconds") ? 30 : 1;
            int delta = event.isRightClick() ? -step : step;
            int minimum = setting.path().equals("companion_follow_distance") ? 1 : 0;
            if (setting.path().equals("max_mobs_dead")
                    || setting.path().equals("max_mobs_reincarnated")
                    || setting.path().equals("berserk_kills_needed")
                    || setting.path().equals("berserk_strength_level")
                    || setting.path().equals("berserk_duration_seconds")) minimum = 1;
            plugin.getConfig().set(setting.path(), Math.max(minimum, current + delta));
        }
        event.getView().getTopInventory().setItem(slot, createItem(setting));
        plugin.getCompanions().refresh();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof ConfigHolder) plugin.saveConfig();
    }

    private ItemStack createItem(Setting setting) {
        boolean enabled = plugin.getConfig().getBoolean(setting.path());
        Material material = setting.toggle()
                ? (enabled ? Material.LIME_DYE : Material.GRAY_DYE)
                : setting.material();
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e" + setting.label());
        List<String> lore = new ArrayList<>();
        if (setting.toggle()) {
            lore.add("§7Current: " + (enabled ? "§aON" : "§cOFF"));
            lore.add("§8Click to toggle");
        } else {
            lore.add("§7Current: §a" + plugin.getConfig().get(setting.path()));
            lore.add("§8Left-click: increase");
            lore.add("§8Right-click: decrease");
            if (setting.path().equals("dead_summon_cooldown")) lore.add("§8Shift-click: change by 10s");
            if (setting.path().equals("berserk_cooldown_seconds")) lore.add("§8Change by 30s");
        }
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, setting.path());
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack refreshItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a§lREFRESH PLUGIN");
        meta.setLore(List.of("§7Click to apply changes", "§7Reloads config without restarting server"));
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "refresh");
        item.setItemMeta(meta);
        return item;
    }

    private static final class ConfigHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }
}
