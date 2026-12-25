package dev.soulcompanions.ability;

import org.bukkit.entity.Player;
import dev.soulcompanions.SoulCompanionsPlugin;

public final class ReincarnatedAbility implements CompanionAbility {
    @Override
    public void activate(SoulCompanionsPlugin plugin, Player player) {
        plugin.activateReincarnatedSummon(player);
    }
}
