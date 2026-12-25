package dev.soulcompanions.ability;

import dev.soulcompanions.MobTypes;
import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class DeadAbility {
    private final SoulCompanionsPlugin plugin;

    public DeadAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        long now = System.currentTimeMillis();
        long remaining = plugin.deadReadyAt(player.getUniqueId()) - now;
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
        if (!plugin.spawnOwned(player, type)) return;
        int cooldown = Math.max(0, plugin.getConfig().getInt("dead_summon_cooldown", 10));
        plugin.setDeadReadyAt(player.getUniqueId(), now + cooldown * 1000L);
        player.sendMessage("§aSummoned " + type.name().toLowerCase().replace('_', ' ') + ".");
    }
}
