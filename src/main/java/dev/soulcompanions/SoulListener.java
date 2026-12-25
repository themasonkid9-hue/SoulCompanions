package dev.soulcompanions;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.EquipmentSlot;

public final class SoulListener implements Listener {
    private final SoulCompanionsPlugin plugin;

    public SoulListener(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerSoulData data = plugin.loadOrCreatePlayer(player.getUniqueId());
        if (data.hasSoul()) {
            plugin.companions().showCompanion(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.companions().removeCompanion(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (plugin.getConfig().getBoolean("abilities.require_sneaking", true) && !player.isSneaking()) {
            return;
        }
        PlayerSoulData data = plugin.playerData(player);
        if (!data.hasSoul() || !plugin.isAbilityEnabled(data.type())) {
            return;
        }
        if (plugin.getConfig().getBoolean("abilities.cancel_hand_swap", true)) {
            event.setCancelled(true);
        }
        plugin.activateAbility(player, data);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        PlayerSoulData victimData = plugin.playerData(victim);
        Player killer = victim.getKiller();
        if (killer != null) {
            PlayerSoulData killerData = plugin.playerData(killer);
            if (killerData.type() == CompanionType.ALIVE && victimData.hasSoul()) {
                victimData.setType(null);
                plugin.savePlayer(victim.getUniqueId(), victimData);
                plugin.companions().removeCompanion(victim.getUniqueId());
                killerData.addSoulKill();
                int required = Math.max(1, plugin.getConfig().getInt("berserk_kills_needed", 5));
                if (!killerData.berserkUnlocked() && killerData.soulKills() >= required) {
                    killerData.setBerserkUnlocked(true);
                    killer.sendTitle("§cBERSERK UNLOCKED", "§fYou have unlocked BERSERK MODE permanently!", 10, 70, 20);
                    killer.sendMessage("§fYou have unlocked BERSERK MODE permanently!");
                }
                plugin.savePlayer(killer.getUniqueId(), killerData);
                killer.sendMessage("§bSoul stolen! Soul kills: §f" + killerData.soulKills());
                return;
            }
        }
        if (killer == null && plugin.getConfig().getBoolean("lose_soul_on_natural_death", false)
                && victimData.hasSoul()) {
            victimData.setType(null);
            plugin.savePlayer(victim.getUniqueId(), victimData);
            plugin.companions().removeCompanion(victim.getUniqueId());
        }
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }
        PlayerSoulData data = plugin.playerData(killer);
        var entity = event.getEntity();
        if (data.type() != CompanionType.REINCARNATED || !data.hasSoul()
                || entity instanceof Player || !entity.getType().isAlive()) {
            return;
        }
        if (data.unlockedMobs().add(entity.getType())) {
            plugin.savePlayer(killer.getUniqueId(), data);
            killer.sendMessage("§dUnlocked summon: §f" + entity.getType().name());
        }
    }

    @EventHandler
    public void onSummonTarget(EntityTargetLivingEntityEvent event) {
        Entity entity = event.getEntity();
        if (event.getTarget() instanceof Player player
                && plugin.companions().isOwnedSummon(entity, player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSoulUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND
                || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !plugin.soulItem().isSoul(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        PlayerSoulData data = plugin.playerData(player);
        if (data.hasSoul()) {
            player.sendMessage("§cYou already have a Soul Companion.");
            return;
        }
        CompanionType[] values = CompanionType.values();
        data.setType(values[ThreadLocalRandom.current().nextInt(values.length)]);
        event.getItem().setAmount(event.getItem().getAmount() - 1);
        plugin.savePlayer(player.getUniqueId(), data);
        plugin.companions().showCompanion(player);
        player.sendMessage("§bYour soul has returned. You are now §f" + data.type().displayName() + "§b.");
    }
}
