package dev.soulcompanions.ability;

import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class DemonAbility {
    private final SoulCompanionsPlugin plugin;

    public DemonAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        if (!player.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) {
            player.sendMessage("§cHold a sword to activate Hellfire Burst.");
            return;
        }
        int affected = 0;
        for (var entity : player.getNearbyEntities(4, 3, 4)) {
            if (!(entity instanceof LivingEntity target) || target == player
                    || target.getLocation().distanceSquared(player.getLocation()) > 16
                    || !plugin.isEnemy(player, target)) continue;
            target.damage(4, player);
            target.setFireTicks(Math.max(target.getFireTicks(), 60));
            affected++;
        }
        player.sendMessage(affected == 0 ? "§7Hellfire Burst found no enemies."
                : "§4Hellfire Burst hit " + affected + " enemy/enemies.");
    }

    public void applyBloodlust(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        int hearts = Math.min(Math.max(0, plugin.getConfig().getInt("demon_bloodlust_max_hearts", 10)),
                soul.demonBloodlustStacks());
        soul.demonBloodlustStacks(hearts);
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute != null) {
            double newMaximum = 20 + hearts * 2.0;
            double gainedMaximum = newMaximum - attribute.getBaseValue();
            attribute.setBaseValue(newMaximum);
            if (gainedMaximum > 0 && !player.isDead()) {
                player.setHealth(Math.min(newMaximum, player.getHealth() + gainedMaximum));
            } else if (player.getHealth() > newMaximum) {
                player.setHealth(newMaximum);
            }
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().name().endsWith("_SWORD")) {
            ItemMeta meta = held.getItemMeta();
            meta.setDisplayName("§4Bloodlust");
            meta.setLore(List.of("§7Bonus hearts: §c+" + hearts, "§7SHIFT + F: Hellfire Burst"));
            held.setItemMeta(meta);
        }
    }

    public void resetBloodlust(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        soul.demonBloodlustStacks(0);
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute != null) attribute.setBaseValue(20);
        if (!player.isDead() && player.getHealth() > 20) player.setHealth(20);
    }
}
