package dev.soulcompanions;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class SoulItem {
    private final SoulCompanionsPlugin plugin;

    public SoulItem(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public ItemStack create() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§bSoul");
        meta.setLore(java.util.List.of("§7Right-click to restore a Soul Companion."));
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(
                key(), PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isSoul(ItemStack item) {
        if (item == null || item.getType() != Material.NETHER_STAR || !item.hasItemMeta()) {
            return false;
        }
        Byte marker = item.getItemMeta().getPersistentDataContainer().get(key(), PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    private NamespacedKey key() {
        return new NamespacedKey(plugin, "soul_item");
    }
}
