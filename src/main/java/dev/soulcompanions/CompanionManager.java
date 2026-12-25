package dev.soulcompanions;

import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CompanionManager {
    private final SoulCompanionsPlugin plugin;
    private final Map<UUID, ArmorStand> companions = new HashMap<>();
    private BukkitTask task;
    private int rainbowIndex;
    private static final Color[] RAINBOW = {
            Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA, Color.BLUE, Color.FUCHSIA
    };

    public CompanionManager(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 5L);
    }

    public void refresh() {
        for (Player player : plugin.getServer().getOnlinePlayers()) update(player);
    }

    public void update(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        if (soul.type() == null) {
            remove(player.getUniqueId());
            return;
        }
        ArmorStand stand = companions.get(player.getUniqueId());
        if (stand == null || !stand.isValid()) {
            Location spawn = companionLocation(player);
            stand = player.getWorld().spawn(spawn, ArmorStand.class);
            stand.setSmall(true);
            stand.setMarker(true);
            stand.setGravity(false);
            stand.setInvulnerable(true);
            stand.setSilent(true);
            stand.setCollidable(false);
            stand.setBasePlate(false);
            stand.setArms(true);
            stand.setPersistent(false);
            companions.put(player.getUniqueId(), stand);
        }
        stand.getEquipment().setHelmet(coloredLeather(Material.LEATHER_HELMET, soul.type()));
        stand.getEquipment().setChestplate(coloredLeather(Material.LEATHER_CHESTPLATE, soul.type()));
        stand.getEquipment().setLeggings(coloredLeather(Material.LEATHER_LEGGINGS, soul.type()));
        stand.getEquipment().setBoots(coloredLeather(Material.LEATHER_BOOTS, soul.type()));
    }

    public void remove(UUID playerId) {
        ArmorStand stand = companions.remove(playerId);
        if (stand != null && stand.isValid()) stand.remove();
    }

    public void stop() {
        if (task != null) task.cancel();
        companions.values().forEach(stand -> {
            if (stand.isValid()) stand.remove();
        });
        companions.clear();
    }

    private ItemStack coloredLeather(Material material, SoulType type) {
        ItemStack item = new ItemStack(material);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        meta.setColor(type == SoulType.DEAD ? Color.BLACK : Color.WHITE);
        item.setItemMeta(meta);
        return item;
    }

    private void tick() {
        rainbowIndex = (rainbowIndex + 1) % RAINBOW.length;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            PlayerSoul soul = plugin.souls().get(player.getUniqueId());
            if (soul.type() == null) {
                remove(player.getUniqueId());
                continue;
            }
            update(player);
            ArmorStand stand = companions.get(player.getUniqueId());
            if (stand == null) continue;
            Location target = companionLocation(player);
            double followDistance = Math.max(1.0, plugin.getConfig().getDouble("companion_follow_distance", 5));
            if (!stand.getWorld().equals(player.getWorld())
                    || stand.getLocation().distanceSquared(player.getLocation()) > followDistance * followDistance
                    || stand.getLocation().distanceSquared(target) > 0.25) {
                stand.teleport(target);
            }
            emitHalo(stand.getLocation(), soul.type());
        }
    }

    private Location companionLocation(Player player) {
        org.bukkit.util.Vector side = player.getLocation().getDirection().setY(0);
        if (side.lengthSquared() < 0.001) side.setX(1);
        side.normalize().rotateAroundY(Math.PI / 2).multiply(1.2);
        return player.getLocation().clone().add(side).add(0, 0.15, 0);
    }

    private void emitHalo(Location companion, SoulType type) {
        Location center = companion.clone().add(0, 1.05, 0);
        int points = 12;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2 * i) / points;
            Location point = center.clone().add(Math.cos(angle) * 0.28, 0, Math.sin(angle) * 0.28);
            Color color = haloColor(type, i);
            companion.getWorld().spawnParticle(
                    Particle.DUST, point, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(color, 1.15f)
            );
        }
    }

    private Color haloColor(SoulType type, int point) {
        String path = switch (type) {
            case ALIVE -> "halos.alive_halo_color";
            case DEAD -> "halos.dead_halo_color";
            case REINCARNATED -> "halos.reincarnated_halo_color";
        };
        String configured = plugin.getConfig().getString(path, type == SoulType.DEAD ? "BLACK" : "WHITE");
        if (type == SoulType.REINCARNATED && "RAINBOW".equalsIgnoreCase(configured)) {
            return RAINBOW[(point + rainbowIndex) % RAINBOW.length];
        }
        try {
            return DyeColor.valueOf(configured.toUpperCase(java.util.Locale.ROOT)).getColor();
        } catch (IllegalArgumentException ex) {
            return type == SoulType.DEAD ? Color.BLACK : Color.WHITE;
        }
    }
}
