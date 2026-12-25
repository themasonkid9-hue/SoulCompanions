package com.soulcompanions;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class ReincarnatedCompanion extends CompanionAbility {
    public ReincarnatedCompanion(SoulCompanionsPlugin plugin) {
        super(plugin);
    }

    @Override
    public boolean summon(Player player, EntityType type) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        if (soul == null || !soul.unlockedMobs().contains(type)) {
            player.sendMessage("§cYou have not unlocked that mob type.");
            return false;
        }
        if (!type.isAlive() || type == EntityType.PLAYER) {
            player.sendMessage("§cThat entity cannot be summoned.");
            return false;
        }
        return plugin.mobSummoner().summon(player, type, false);
    }
}
