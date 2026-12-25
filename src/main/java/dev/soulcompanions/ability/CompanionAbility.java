package dev.soulcompanions.ability;

import org.bukkit.entity.Player;
import dev.soulcompanions.SoulCompanionsPlugin;

public interface CompanionAbility {
    void activate(SoulCompanionsPlugin plugin, Player player);
}
