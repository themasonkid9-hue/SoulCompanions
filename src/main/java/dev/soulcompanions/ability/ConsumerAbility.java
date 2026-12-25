package dev.soulcompanions.ability;

import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class ConsumerAbility {
    private final SoulCompanionsPlugin plugin;

    public ConsumerAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        if (!soul.berserkUnlocked()) {
            player.sendMessage("§cBerserk Mode is not unlocked yet. Soul steals: "
                    + soul.soulKills() + "/" + plugin.getConfig().getInt("berserk_kills_needed", 5));
            return;
        }
        long remaining = soul.berserkReadyAt() - System.currentTimeMillis();
        if (remaining > 0) {
            player.sendMessage("§cBerserk is on cooldown for " + ((remaining + 999) / 1000) + "s.");
            return;
        }
        int strength = Math.max(1, plugin.getConfig().getInt("berserk_strength_level", 3));
        int duration = Math.max(1, plugin.getConfig().getInt("berserk_duration_seconds", 3));
        int cooldown = Math.max(0, plugin.getConfig().getInt("berserk_cooldown_seconds", 300));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration * 20, strength - 1));
        soul.berserkReadyAt(System.currentTimeMillis() + cooldown * 1000L);
        plugin.souls().save();
        player.sendMessage("§aBerserk Mode activated!");
    }
}
