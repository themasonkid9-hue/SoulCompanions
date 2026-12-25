package dev.soulcompanions.ability;

import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public final class ExorcistAbility {
    private final SoulCompanionsPlugin plugin;

    public ExorcistAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        double radius = Math.max(0.0, plugin.getConfig().getDouble("exorcist_drain_radius", 4));
        double baseHearts = Math.max(0.0, plugin.getConfig().getDouble("exorcist_base_drain_hearts", 0.5));
        double hearts = baseHearts + Math.min(3, soul.exorcistKills()) * 0.5;
        double damage = hearts * 2.0;
        double totalDrained = 0;
        for (var entity : player.getNearbyEntities(radius, radius, radius)) {
            if (!(entity instanceof LivingEntity target) || target == player
                    || target.getLocation().distanceSquared(player.getLocation()) > radius * radius
                    || !plugin.isEnemy(player, target)) continue;
            double healthBefore = target.getHealth();
            target.damage(damage, player);
            totalDrained += Math.max(0, healthBefore - target.getHealth());
        }
        if (totalDrained <= 0) {
            player.sendMessage("§7No enemies were within drain range.");
            return;
        }
        double maxHealth = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        player.setHealth(Math.min(maxHealth, player.getHealth() + totalDrained));
        player.sendMessage("§5Drained " + String.format(java.util.Locale.ROOT, "%.1f", totalDrained / 2)
                + " hearts.");
    }
}
