package dev.soulcompanions.ability;

import dev.soulcompanions.MobTypes;
import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class CorpseAbility {
    private final SoulCompanionsPlugin plugin;

    public CorpseAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        long now = System.currentTimeMillis();
        long remaining = soul.deadReadyAt() - now;
        if (remaining > 0) {
            player.sendMessage("§cSummon cooldown: " + ((remaining + 999) / 1000) + "s.");
            return;
        }
        int maximum = Math.max(1, plugin.getConfig().getInt("max_mobs_dead", 5));
        if (plugin.summons().ownedBy(player.getUniqueId()).size() >= maximum) {
            player.sendMessage("§cYou already have the maximum number of summoned mobs.");
            return;
        }
        EntityType type = soul.selectedMob() == null ? EntityType.ZOMBIE : MobTypes.parse(soul.selectedMob());
        if (!MobTypes.isUndead(type) || !MobTypes.isSummonable(type)) {
            player.sendMessage("§cYour selected summon is not a supported undead mob.");
            return;
        }
        int lifetime = Math.max(1, plugin.getConfig().getInt("corpse_mob_lifetime_seconds", 5));
        if (!plugin.spawnOwned(player, type, lifetime)) return;
        int cooldown = Math.max(0, plugin.getConfig().getInt("dead_summon_cooldown", 10));
        soul.deadReadyAt(now + cooldown * 1000L);
        plugin.souls().save();
        player.sendMessage("§aSummoned " + type.name().toLowerCase().replace('_', ' ') + ".");
    }
}
