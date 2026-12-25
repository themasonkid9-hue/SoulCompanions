package dev.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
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

    private record Setting(String path, Material material, String label, int slot,
                           boolean toggle, double step, double minimum) { }

    private static final List<Setting> SETTINGS = List.of(
            toggle("abilities.shift_f_enabled", "SHIFT + F Enabled", 10),
            toggle("abilities.alive_berserk_shift_f", "Alive SHIFT + F", 11),
            toggle("abilities.dead_summon_shift_f", "Dead SHIFT + F", 12),
            toggle("abilities.reincarnated_summon_shift_f", "Witch SHIFT + F", 13),
            toggle("abilities.exorcist_shift_f", "Exorcist SHIFT + F", 14),
            toggle("abilities.voidborn_shift_f", "Voidborn SHIFT + F", 15),
            toggle("abilities.demon_shift_f", "Demon SHIFT + F", 16),
            toggle("abilities.cancel_hand_swap", "Cancel Hand Swap", 19),
            toggle("abilities.require_sneaking", "Require Sneaking", 20),
            toggle("random_type_on_first_join", "Random Type On First Join", 21),
            toggle("lose_soul_on_natural_death", "Lose Soul On Natural Death", 22),
            toggle("reincarnated_spawn_once_only", "Witch Spawn Once Only", 23),
            number("max_mobs_dead", Material.ZOMBIE_HEAD, "Dead Max Mobs", 28, 1, 1),
            number("max_mobs_reincarnated", Material.EGG, "Witch Max Mobs", 29, 1, 1),
            number("corpse_mob_lifetime_seconds", Material.ROTTEN_FLESH, "Corpse Mob Lifetime (s)", 30, 1, 1),
            number("witch_mob_lifetime_seconds", Material.SPAWNER, "Witch Mob Lifetime (s)", 31, 1, 1),
            number("dead_summon_cooldown", Material.CLOCK, "Dead Cooldown (s)", 32, 1, 0),
            number("berserk_kills_needed", Material.DIAMOND_SWORD, "Berserk Kills Needed", 33, 1, 1),
            number("berserk_strength_level", Material.POTION, "Berserk Strength Level", 34, 1, 1),
            number("berserk_duration_seconds", Material.REDSTONE, "Berserk Duration (s)", 37, 1, 1),
            number("berserk_cooldown_seconds", Material.CLOCK, "Berserk Cooldown (s)", 38, 10, 0),
            number("exorcist_drain_radius", Material.GHAST_TEAR, "Exorcist Radius", 39, 1, 0),
            number("exorcist_base_drain_hearts", Material.GHAST_TEAR, "Exorcist Base Drain (hearts)", 40, 0.5, 0),
            number("voidborn_pull_radius", Material.ENDER_PEARL, "Voidborn Radius", 41, 1, 0),
            number("voidborn_cooldown", Material.CLOCK, "Voidborn Cooldown (s)", 42, 5, 0),
            number("demon_bloodlust_max_hearts", Material.BLAZE_POWDER, "Demon Max Hearts", 43, 1, 0),
            number("companion_follow_distance", Material.LEAD, "Companion Follow Distance", 24, 1, 1)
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
            double current = plugin.getConfig().getDouble(setting.path());
            double delta = event.isRightClick() ? -setting.step() : setting.step();
            double next = Math.max(setting.minimum(), current + delta);
            plugin.getConfig().set(setting.path(), setting.step() % 1 == 0 ? (int) next : next);
        }
        event.getView().getTopInventory().setItem(slot, createItem(setting));
        plugin.getCompanions().refresh();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof ConfigHolder) {
            event.setCancelled(true);
        }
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

    private static Setting toggle(String path, String label, int slot) {
        return new Setting(path, Material.LIME_DYE, label, slot, true, 0, 0);
    }

    private static Setting number(String path, Material material, String label, int slot,
                                  double step, double minimum) {
        return new Setting(path, material, label, slot, false, step, minimum);
    }

    private static final class ConfigHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }
}
