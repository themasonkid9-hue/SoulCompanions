package com.soulcompanions;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class AliveCompanion extends CompanionAbility {
    public AliveCompanion(SoulCompanionsPlugin plugin) {
        super(plugin);
    }

    @Override
    public boolean summon(Player player, EntityType type) {
        player.sendMessage("§cAlive companions cannot summon mobs. Your ability is Soul Steal.");
        return false;
    }
}
