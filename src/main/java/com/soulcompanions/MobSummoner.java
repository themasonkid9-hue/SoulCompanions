package com.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MobSummoner {
    private final SoulCompanionsPlugin plugin;
    private final NamespacedKey ownerKey;
    private final Map<UUID, Set<UUID>> summons = new HashMap<>();
    private final Map<UUID, Long> lastDeadSummon = new HashMap<>();

    public MobSummoner(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "summon_owner");
    }

    public boolean isUndead(EntityType type) {
        return switch (type) {
            case ZOMBIE, SKELETON, WITHER_SKELETON, HUSK, DROWNED, STRAY, PHANTOM, ZOMBIE_VILLAGER,
                    ZOMBIFIED_PIGLIN, ZOGLIN, SKELETON_HORSE, ZOMBIE_HORSE, WITHER, BOGGED, GIANT,
                    PARCHED, CAMEL_HUSK, ZOMBIE_NAUTILUS -> true;
            default -> false;
        };
    }

    public boolean summon(Player owner, EntityType type, boolean deadAbility) {
        prune(owner.getUniqueId());
        Set<UUID> owned = summons.computeIfAbsent(owner.getUniqueId(), ignored -> new HashSet<>());
        int max = Math.max(1, plugin.getConfig().getInt("max_mobs", 5));
        if (owned.size() >= max) {
            owner.sendMessage("§cMax capacity reached (" + max + "/" + max + ")");
            return false;
        }

        long now = System.currentTimeMillis();
        long cooldown = deadAbility ? Math.max(0, plugin.getConfig().getLong("dead_summon_cooldown", 10)) * 1000L : 0L;
        long availableAt = lastDeadSummon.getOrDefault(owner.getUniqueId(), 0L) + cooldown;
        if (deadAbility && now < availableAt) {
            owner.sendMessage("§cSummon cooldown: " + ((availableAt - now + 999) / 1000) + "s.");
            return false;
        }

        Location spawnAt = owner.getLocation().add(owner.getLocation().getDirection().multiply(2));
        Entity entity;
        try {
            entity = owner.getWorld().spawnEntity(spawnAt, type);
        } catch (IllegalArgumentException exception) {
            owner.sendMessage("§cThat mob cannot be summoned here.");
            plugin.getLogger().warning("Could not summon " + type + " for " + owner.getName() + ": " + exception.getMessage());
            return false;
        }
        if (!(entity instanceof LivingEntity living)) {
            entity.remove();
            owner.sendMessage("§cThat mob could not be summoned.");
            return false;
        }
        living.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        living.setRemoveWhenFarAway(false);
        owned.add(living.getUniqueId());
        if (deadAbility) lastDeadSummon.put(owner.getUniqueId(), now);
        plugin.getLogger().fine("Summoned " + type + " for " + owner.getName());
        owner.sendMessage("§aSummoned " + type.name().toLowerCase().replace('_', ' ') + ".");
        return true;
    }

    public UUID ownerOf(Entity entity) {
        String value = entity.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public void markProjectile(Entity projectile, UUID owner) {
        projectile.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
    }

    public void remove(Entity entity) {
        UUID owner = ownerOf(entity);
        if (owner == null) return;
        Set<UUID> owned = summons.get(owner);
        if (owned != null) {
            owned.remove(entity.getUniqueId());
            if (owned.isEmpty()) summons.remove(owner);
        }
    }

    public void removeAll(Player owner) {
        Set<UUID> owned = summons.remove(owner.getUniqueId());
        if (owned == null) {
            owner.sendMessage("§7You have no active summons.");
            return;
        }
        int removed = 0;
        for (UUID id : owned) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null) {
                entity.remove();
                removed++;
            }
        }
        owner.sendMessage("§aDismissed " + removed + " summon(s).");
    }

    public void trackLoadedSummon(Entity entity) {
        UUID owner = ownerOf(entity);
        if (owner != null && entity instanceof LivingEntity && !entity.isDead()) {
            summons.computeIfAbsent(owner, ignored -> new HashSet<>()).add(entity.getUniqueId());
        }
    }

    private void prune(UUID owner) {
        Set<UUID> owned = summons.get(owner);
        if (owned == null) return;
        owned.removeIf(id -> {
            Entity entity = Bukkit.getEntity(id);
            return entity == null || entity.isDead() || !entity.isValid();
        });
        if (owned.isEmpty()) summons.remove(owner);
    }
}
