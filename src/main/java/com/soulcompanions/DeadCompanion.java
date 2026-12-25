package com.soulcompanions;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class DeadCompanion extends CompanionAbility {
    public DeadCompanion(SoulCompanionsPlugin plugin) {
        super(plugin);
    }

    @Override
    public boolean summon(Player player, EntityType type) {
        if (!type.isAlive() || type == EntityType.PLAYER || !plugin.mobSummoner().isUndead(type)) {
            player.sendMessage("§cDead companions can summon undead mobs only.");
            return false;
        }
        return plugin.mobSummoner().summon(player, type, true);
    }
}
