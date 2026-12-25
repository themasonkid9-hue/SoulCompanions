package dev.soulcompanions.ability;

import org.bukkit.entity.Player;
import dev.soulcompanions.SoulCompanionsPlugin;

public final class AliveAbility implements CompanionAbility {
    @Override
    public void activate(SoulCompanionsPlugin plugin, Player player) {
        plugin.activateBerserk(player);
    }
}
