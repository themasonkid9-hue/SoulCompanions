package dev.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class SummonManager {
    private final SoulCompanionsPlugin plugin;
    private final NamespacedKey ownerKey;
    private BukkitTask task;

    public SummonManager(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
        ownerKey = new NamespacedKey(plugin, "summon_owner");
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::directSummons, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
    }

    public NamespacedKey ownerKey() {
        return ownerKey;
    }

    public UUID owner(Entity entity) {
        String value = entity.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public List<Entity> ownedBy(UUID ownerId) {
        List<Entity> entities = new ArrayList<>();
        for (var world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (ownerId.equals(owner(entity))) entities.add(entity);
            }
        }
        return entities;
    }

    public void dismiss(UUID ownerId) {
        ownedBy(ownerId).forEach(Entity::remove);
    }

    public void markOwned(Entity entity, UUID ownerId) {
        entity.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, ownerId.toString());
    }

    private void directSummons() {
        for (var world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                UUID ownerId = owner(entity);
                if (ownerId == null || !(entity instanceof Mob mob) || !mob.isValid()) continue;
                Player owner = Bukkit.getPlayer(ownerId);
                if (owner == null || !owner.isOnline() || !owner.getWorld().equals(entity.getWorld())) continue;
                LivingEntity target = entity.getNearbyEntities(16, 8, 16).stream()
                        .filter(LivingEntity.class::isInstance)
                        .map(LivingEntity.class::cast)
                        .filter(candidate -> candidate.isValid() && !candidate.isDead())
                        .filter(candidate -> !(candidate instanceof Player))
                        .filter(candidate -> candidate != owner)
                        .filter(candidate -> !ownerId.equals(owner(candidate)))
                        .filter(candidate -> candidate instanceof Monster)
                        .min(Comparator.comparingDouble(candidate -> candidate.getLocation().distanceSquared(entity.getLocation())))
                        .orElse(null);
                if (target != null) mob.setTarget(target);
                else if (mob.getTarget() != null && mob.getTarget() instanceof Player) mob.setTarget(null);
            }
        }
    }
}
