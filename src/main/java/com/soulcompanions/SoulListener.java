package com.soulcompanions;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.util.UUID;

public final class SoulListener implements Listener {
    private final SoulCompanionsPlugin plugin;

    public SoulListener(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.initializePlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.visuals().remove(event.getPlayer());
    }

    @EventHandler
    public void onSoulUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !plugin.isSoulItem(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        PlayerSoul existing = plugin.souls().get(player.getUniqueId());
        if (existing != null && existing.hasSoul()) {
            player.sendMessage("§cYou already have a Soul Companion.");
            return;
        }
        CompanionType selected = plugin.randomType();
        plugin.assignSoul(player.getUniqueId(), selected);
        ItemStack held = player.getInventory().getItemInMainHand();
        held.setAmount(held.getAmount() - 1);
        player.sendMessage("§aYour soul has returned. You are now §f" + selected.displayName() + "§a.");
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        plugin.mobSummoner().remove(dead);

        if (dead instanceof Player victim) {
            Player killer = victim.getKiller();
            if (killer != null && !killer.equals(victim)) tryStealSoul(killer, victim);
            else if (plugin.getConfig().getBoolean("lose_soul_on_natural_death", false)) loseSoul(victim);
            return;
        }

        Player killer = dead.getKiller();
        if (killer == null || !(dead instanceof Mob)) return;
        PlayerSoul soul = plugin.souls().get(killer.getUniqueId());
        if (soul == null || !soul.hasSoul() || soul.type() != CompanionType.REINCARNATED) return;
        soul.unlockedMobs().add(dead.getType());
        plugin.saveSouls();
        killer.sendMessage("§dReincarnation unlocked: §f" + dead.getType().name().toLowerCase().replace('_', ' ') + "§d.");
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        UUID summonOwner = plugin.mobSummoner().ownerOf(event.getDamager());
        if (event.getEntity() instanceof Player player) {
            if (player.getUniqueId().equals(summonOwner)) {
                event.setCancelled(true);
                return;
            }
            Entity attacker = event.getDamager();
            if (attacker instanceof LivingEntity living) setSummonsTarget(player, living);
        }
        if (event.getDamager() instanceof Player attacker && event.getEntity() instanceof LivingEntity target
                && !target.equals(attacker)) {
            setSummonsTarget(attacker, target);
        }
        if (summonOwner != null && event.getEntity() instanceof LivingEntity target
                && target instanceof Player targetPlayer && summonOwner.equals(targetPlayer.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) plugin.mobSummoner().trackLoadedSummon(entity);
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        ProjectileSource source = event.getEntity().getShooter();
        if (source instanceof Entity shooter) {
            UUID owner = plugin.mobSummoner().ownerOf(shooter);
            if (owner != null) plugin.mobSummoner().markProjectile(event.getEntity(), owner);
        }
    }

    private void tryStealSoul(Player killer, Player victim) {
        PlayerSoul killerSoul = plugin.souls().get(killer.getUniqueId());
        PlayerSoul victimSoul = plugin.souls().get(victim.getUniqueId());
        if (killerSoul == null || !killerSoul.hasSoul() || killerSoul.type() != CompanionType.ALIVE
                || victimSoul == null || !victimSoul.hasSoul() || victimSoul.type() == null) return;

        killerSoul.setType(victimSoul.type());
        killerSoul.setHasSoul(true);
        killerSoul.setStolenFrom(victim.getUniqueId().toString());
        killerSoul.unlockedMobs().clear();
        killerSoul.unlockedMobs().addAll(victimSoul.unlockedMobs());
        victimSoul.setType(null);
        victimSoul.setHasSoul(false);
        victimSoul.setStolenFrom(null);
        victimSoul.unlockedMobs().clear();
        plugin.saveSouls();
        killer.sendMessage("§aYou stole " + victim.getName() + "'s §f" + killerSoul.type().displayName() + "§a soul!");
        victim.sendMessage("§cYour soul was taken by " + killer.getName() + ".");
    }

    private void loseSoul(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        if (soul == null) return;
        soul.setType(null);
        soul.setHasSoul(false);
        soul.setStolenFrom(null);
        soul.unlockedMobs().clear();
        plugin.saveSouls();
    }

    private void setSummonsTarget(Player owner, LivingEntity target) {
        if (target instanceof Player targetPlayer && targetPlayer.equals(owner)) return;
        for (Entity entity : owner.getWorld().getEntities()) {
            if (owner.getUniqueId().equals(plugin.mobSummoner().ownerOf(entity)) && entity instanceof Mob mob && mob.isValid()) {
                mob.setTarget(target);
            }
        }
    }
}
