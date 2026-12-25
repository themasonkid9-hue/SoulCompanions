package dev.soulcompanions.ability;

import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class VoidbornAbility {
    private final SoulCompanionsPlugin plugin;

    public VoidbornAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        long now = System.currentTimeMillis();
        long remaining = soul.voidbornReadyAt() - now;
        if (remaining > 0) {
            player.sendMessage("§cVoid Pull cooldown: " + ((remaining + 999) / 1000) + "s.");
            return;
        }
        double radius = Math.max(0.0, plugin.getConfig().getDouble("voidborn_pull_radius", 6));
        int kills = Math.min(3, soul.voidbornKills());
        int amplifier = kills == 0 ? 0 : kills == 1 ? 1 : kills == 2 ? 1 : 2;
        int duration = kills >= 2 ? 60 : 40;
        double damage = kills >= 3 ? 2 : kills == 2 ? 1 : 0;
        int affected = 0;
        for (var entity : player.getNearbyEntities(radius, radius, radius)) {
            if (!(entity instanceof LivingEntity target) || target == player
                    || target.getLocation().distanceSquared(player.getLocation()) > radius * radius
                    || !plugin.isEnemy(player, target)) continue;
            Vector pull = player.getLocation().toVector().subtract(target.getLocation().toVector());
            if (pull.lengthSquared() > 0.0001) {
                target.setVelocity(pull.normalize().multiply(0.8).setY(0.35));
            }
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, amplifier));
            if (damage > 0) target.damage(damage, player);
            affected++;
        }
        if (affected == 0) {
            player.sendMessage("§7No enemies were within Void Pull range.");
            return;
        }
        int cooldown = Math.max(0, plugin.getConfig().getInt("voidborn_cooldown", 45));
        soul.voidbornReadyAt(now + cooldown * 1000L);
        plugin.souls().save();
        player.sendMessage("§5Void Pull affected " + affected + " enemy/enemies.");
    }
}
