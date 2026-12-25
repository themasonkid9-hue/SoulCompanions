package com.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class SoulDataStore {
    private final SoulCompanionsPlugin plugin;
    private final File file;
    private YamlConfiguration data;

    public SoulDataStore(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = data.getConfigurationSection("players");
        if (players == null) return;
        for (String id : players.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(id);
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Ignoring invalid player UUID in data.yml: " + id);
                continue;
            }
            ConfigurationSection section = players.getConfigurationSection(id);
            if (section == null) continue;
            CompanionType type = CompanionType.parse(section.getString("type"));
            boolean hasSoul = section.getBoolean("has_soul", type != null);
            PlayerSoul soul = new PlayerSoul(type, hasSoul && type != null);
            for (String mob : section.getStringList("unlocked_mobs")) {
                try {
                    EntityType entityType = EntityType.valueOf(mob);
                    if (entityType.isAlive() && entityType != EntityType.PLAYER) soul.unlockedMobs().add(entityType);
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning("Ignoring unknown unlocked mob in data.yml: " + mob);
                }
            }
            soul.setStolenFrom(section.getString("stolen_from"));
            plugin.souls().put(uuid, soul);
        }
    }

    public void save() {
        if (data == null) data = new YamlConfiguration();
        data.set("players", null);
        for (var entry : plugin.souls().entrySet()) {
            String path = "players." + entry.getKey();
            PlayerSoul soul = entry.getValue();
            data.set(path + ".type", soul.type() == null ? null : soul.type().name());
            data.set(path + ".has_soul", soul.hasSoul());
            data.set(path + ".unlocked_mobs", soul.unlockedMobs().stream().map(Enum::name).toList());
            data.set(path + ".stolen_from", soul.stolenFrom());
        }
        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save data.yml: " + exception.getMessage());
        }
    }
}
