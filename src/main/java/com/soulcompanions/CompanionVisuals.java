package com.soulcompanions;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CompanionVisuals {
    private final SoulCompanionsPlugin plugin;
    private final Map<UUID, ArmorStand> stands = new HashMap<>();
    private BukkitTask task;

    public CompanionVisuals(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = BukkitTaskRunner.runRepeating(plugin, this::tick, 1L, 5L);
    }

    public void stop() {
        if (task != null) task.cancel();
        stands.values().forEach(ArmorStand::remove);
        stands.clear();
    }

    public void remove(Player player) {
        ArmorStand stand = stands.remove(player.getUniqueId());
        if (stand != null) stand.remove();
    }

    private void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            PlayerSoul soul = plugin.souls().get(player.getUniqueId());
            if (soul == null || !soul.hasSoul() || soul.type() == null) {
                remove(player);
                continue;
            }
            ArmorStand stand = stands.get(player.getUniqueId());
            if (stand == null || !stand.isValid()) {
                stand = spawn(player, soul.type());
                stands.put(player.getUniqueId(), stand);
            }
            Location target = companionLocation(player);
            if (stand.getWorld() != target.getWorld() || stand.getLocation().distanceSquared(target) > 0.04) {
                stand.teleport(target);
            }
            setArmor(stand, soul.type());
            if (soul.type() == CompanionType.REINCARNATED) emitHalo(stand);
        }
    }

    private ArmorStand spawn(Player player, CompanionType type) {
        ArmorStand stand = player.getWorld().spawn(companionLocation(player), ArmorStand.class, armorStand -> {
            armorStand.setVisible(false);
            armorStand.setSmall(true);
            armorStand.setMarker(true);
            armorStand.setArms(true);
            armorStand.setBasePlate(false);
            armorStand.setGravity(false);
            armorStand.setInvulnerable(true);
            armorStand.setPersistent(false);
            armorStand.setSilent(true);
        });
        setArmor(stand, type);
        return stand;
    }

    private Location companionLocation(Player player) {
        float yaw = player.getLocation().getYaw();
        double radians = Math.toRadians(yaw);
        double distance = plugin.getConfig().getDouble("companion_follow_distance", 1.25);
        double x = -Math.sin(radians) * distance;
        double z = Math.cos(radians) * distance;
        return player.getLocation().clone().add(x, 0.05, z).setDirection(player.getLocation().getDirection());
    }

    private void setArmor(ArmorStand stand, CompanionType type) {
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

    private void emitHalo(ArmorStand stand) {
        World world = stand.getWorld();
        Location center = stand.getLocation().add(0, 1.15, 0);
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12;
            world.spawnParticle(Particle.DUST,
                    center.clone().add(Math.cos(angle) * 0.22, 0, Math.sin(angle) * 0.22),
                    1, new Particle.DustOptions(Color.fromRGB(255, 215, 0), 0.8f));
        }
    }
}
