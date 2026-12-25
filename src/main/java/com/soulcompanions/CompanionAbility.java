package com.soulcompanions;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public abstract class CompanionAbility {
    protected final SoulCompanionsPlugin plugin;

    protected CompanionAbility(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public abstract boolean summon(Player player, EntityType type);
}
