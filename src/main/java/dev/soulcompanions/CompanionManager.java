package dev.soulcompanions;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import dev.soulcompanions.SoulCompanionsPlugin;

public final class CompanionManager {
    private static final Set<EntityType> UNDEAD_TYPES = EnumSet.of(
            EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER, EntityType.HUSK,
            EntityType.DROWNED, EntityType.SKELETON, EntityType.STRAY,
            EntityType.WITHER_SKELETON, EntityType.ZOMBIFIED_PIGLIN,
            EntityType.PHANTOM, EntityType.ZOGLIN, EntityType.WITHER,
            EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);

    private final SoulCompanionsPlugin plugin;
    private final Map<UUID, UUID> companionEntities = new HashMap<>();

    public CompanionManager(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
        new BukkitRunnable() {
            @Override
            public void run() {
                tick();
            }
        }.runTaskTimer(plugin, 1L, 3L);
    }

    public static boolean isUndead(EntityType type) {
        return UNDEAD_TYPES.contains(type);
    }

    public void showCompanion(Player player) {
        removeCompanion(player.getUniqueId());
        PlayerSoulData data = plugin.playerData(player);
        if (!data.hasSoul()) {
            return;
        }
        ArmorStand stand = player.getWorld().spawn(player.getLocation(), ArmorStand.class, entity -> {
            entity.setInvisible(false);
            entity.setSmall(true);
            entity.setMarker(true);
            entity.setInvulnerable(true);
            entity.setGravity(false);
            entity.setSilent(true);
            entity.setCollidable(false);
            entity.setCanPickupItems(false);
            entity.setPersistent(true);
            entity.setArms(true);
            entity.setBasePlate(false);
            entity.setCustomName(data.type().displayName() + " Soul Companion");
            entity.setCustomNameVisible(false);
            equip(entity, data.type());
        });
        companionEntities.put(player.getUniqueId(), stand.getUniqueId());
    }

    public void removeCompanion(UUID owner) {
        UUID entityId = companionEntities.remove(owner);
        if (entityId == null) {
            return;
        }
        Entity entity = plugin.getServer().getEntity(entityId);
        if (entity != null) {
            entity.remove();
        }
    }

    public void refreshCompanion(Player player) {
        showCompanion(player);
    }

    public int ownedSummonCount(UUID owner) {
        int count = 0;
        for (var world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (isOwnedSummon(entity, owner)) {
                    count++;
                }
            }
        }
        return count;
    }

    public boolean isOwnedSummon(Entity entity, UUID owner) {
        String storedOwner = entity.getPersistentDataContainer()
                .get(plugin.summonOwnerKey(), PersistentDataType.STRING);
        return storedOwner != null && storedOwner.equals(owner.toString());
    }

    public void markSummon(LivingEntity entity, Player owner) {
        entity.getPersistentDataContainer().set(
                plugin.summonOwnerKey(), PersistentDataType.STRING, owner.getUniqueId().toString());
        entity.setCustomNameVisible(false);
        entity.setRemoveWhenFarAway(false);
    }

    public void dismissSummons(UUID owner) {
        for (var world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (isOwnedSummon(entity, owner)) {
                    entity.remove();
                }
            }
        }
    }

    private void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            PlayerSoulData data = plugin.playerData(player);
            UUID id = companionEntities.get(player.getUniqueId());
            Entity companion = id == null ? null : plugin.getServer().getEntity(id);
            if (!data.hasSoul()) {
                if (companion != null) {
                    companion.remove();
                }
                companionEntities.remove(player.getUniqueId());
            } else if (!(companion instanceof ArmorStand)) {
                showCompanion(player);
            } else {
                Location target = companionLocation(player);
                if (!companion.getWorld().equals(player.getWorld())) {
                    companion.teleport(target);
                } else {
                    double distanceSquared = companion.getLocation().distanceSquared(target);
                    double teleportDistance = Math.max(1,
                            plugin.getConfig().getDouble("companion_follow_distance", 40));
                    if (distanceSquared > teleportDistance * teleportDistance) {
                        companion.teleport(target);
                    } else if (distanceSquared > 0.25) {
                        Vector toTarget = target.toVector().subtract(companion.getLocation().toVector());
                        companion.teleport(companion.getLocation().add(toTarget.multiply(0.4)));
                    }
                }
                if (data.type() == CompanionType.REINCARNATED) {
                    drawHalo(target.clone().add(0, 1.15, 0));
                }
            }
        }
        keepSummonsFriendly();
    }

    private void keepSummonsFriendly() {
        for (var world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof Mob mob)) {
                    continue;
                }
                String ownerValue = entity.getPersistentDataContainer()
                        .get(plugin.summonOwnerKey(), PersistentDataType.STRING);
                if (ownerValue == null) {
                    continue;
                }
                UUID ownerId;
                try {
                    ownerId = UUID.fromString(ownerValue);
                } catch (IllegalArgumentException ignored) {
                    continue;
                }
                if (mob.getTarget() instanceof Player target && target.getUniqueId().equals(ownerId)) {
                    mob.setTarget(null);
                }
                Player nearest = null;
                double nearestDistance = 16 * 16;
                for (Player candidate : world.getPlayers()) {
                    if (candidate.getUniqueId().equals(ownerId)) {
                        continue;
                    }
                    double distance = candidate.getLocation().distanceSquared(entity.getLocation());
                    if (distance < nearestDistance) {
                        nearest = candidate;
                        nearestDistance = distance;
                    }
                }
                if (nearest != null) {
                    mob.setTarget(nearest);
                }
            }
        }
    }

    private Location companionLocation(Player player) {
        Location location = player.getLocation();
        Vector direction = location.getDirection().setY(0);
        if (direction.lengthSquared() < 0.01) {
            direction = new Vector(0, 0, 1);
        }
        direction.normalize();
        Vector right = new Vector(-direction.getZ(), 0, direction.getX());
        location.add(right.multiply(0.9)).subtract(direction.multiply(1.0)).add(0, 0.15, 0);
        return location;
    }

    private void drawHalo(Location center) {
        for (int i = 0; i < 12; i++) {
            double angle = (Math.PI * 2 * i) / 12;
            Location point = center.clone().add(Math.cos(angle) * 0.28, 0, Math.sin(angle) * 0.28);
            center.getWorld().spawnParticle(Particle.END_ROD, point, 1, 0, 0, 0, 0);
        }
    }

    private void equip(ArmorStand stand, CompanionType type) {
        Color color = type == CompanionType.DEAD ? Color.BLACK : Color.WHITE;
        stand.getEquipment().setHelmet(leather(Material.LEATHER_HELMET, color));
        stand.getEquipment().setChestplate(leather(Material.LEATHER_CHESTPLATE, color));
        stand.getEquipment().setLeggings(leather(Material.LEATHER_LEGGINGS, color));
        stand.getEquipment().setBoots(leather(Material.LEATHER_BOOTS, color));
    }

    private ItemStack leather(Material material, Color color) {
        ItemStack item = new ItemStack(material);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        meta.setColor(color);
        item.setItemMeta(meta);
        return item;
    }
}
