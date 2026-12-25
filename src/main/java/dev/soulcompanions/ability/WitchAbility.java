package dev.soulcompanions.ability;

import dev.soulcompanions.MobTypes;
import dev.soulcompanions.PlayerSoul;
import dev.soulcompanions.SoulCompanionsPlugin;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class WitchAbility {
    private final SoulCompanionsPlugin plugin;

    public WitchAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void activate(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        int maximum = Math.max(1, plugin.getConfig().getInt("max_mobs_reincarnated", 1));
        if (plugin.summons().ownedBy(player.getUniqueId()).size() >= maximum) {
            player.sendMessage("§cDismiss your active summon before summoning another.");
            return;
        }
        String selected = soul.selectedMob();
        if (selected == null) {
            selected = soul.unlockedMobs().stream()
                    .filter(name -> !plugin.getConfig().getBoolean("reincarnated_spawn_once_only", true)
                            || !soul.usedMobs().contains(name))
                    .sorted().findFirst().orElse(null);
        }
        if (selected == null || !soul.unlockedMobs().contains(selected)) {
            player.sendMessage("§cYou have no mob unlocked. Kill a mob to unlock its type.");
            return;
        }
        if (plugin.getConfig().getBoolean("reincarnated_spawn_once_only", true)
                && soul.usedMobs().contains(selected)) {
            player.sendMessage("§cYou already summoned that mob. Kill its type again to unlock it.");
            return;
        }
        EntityType type = MobTypes.parse(selected);
        int lifetime = Math.max(1, plugin.getConfig().getInt("witch_mob_lifetime_seconds", 5));
        if (!MobTypes.isSummonable(type) || !plugin.spawnOwned(player, type, lifetime)) return;
        if (plugin.getConfig().getBoolean("reincarnated_spawn_once_only", true)) {
            soul.usedMobs().add(selected);
        }
        plugin.souls().save();
        for (Entity entity : plugin.summons().ownedBy(player.getUniqueId())) {
            entity.setCustomName("§d" + type.name().toLowerCase().replace('_', ' '));
        }
        player.sendMessage("§aReincarnated " + type.name().toLowerCase().replace('_', ' ') + ".");
    }
}
