package dev.soulcompanions;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class SoulDataStore {
    private final SoulCompanionsPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerSoul> souls = new HashMap<>();
    private YamlConfiguration data;

    public SoulDataStore(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    public PlayerSoul get(UUID uuid) {
        return souls.computeIfAbsent(uuid, ignored -> new PlayerSoul());
    }

    public boolean contains(UUID uuid) {
        return souls.containsKey(uuid);
    }

    public void load() {
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            data = new YamlConfiguration();
            return;
        }
        data = YamlConfiguration.loadConfiguration(file);
        souls.clear();
        ConfigurationSection players = data.getConfigurationSection("players");
        if (players == null) return;
        for (String id : players.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(id);
                ConfigurationSection section = players.getConfigurationSection(id);
                if (section == null) continue;
                PlayerSoul soul = new PlayerSoul();
                String type = section.getString("type");
                if (type != null) soul.type(SoulType.parse(type));
                for (String key : section.getKeys(false)) {
                    switch (key) {
                        case "soul_kills" -> {
                            soul.soulKills(section.getInt(key));
                        }
                        case "berserk_unlocked" -> soul.berserkUnlocked(section.getBoolean(key));
                        case "berserk_ready_at" -> soul.berserkReadyAt(section.getLong(key));
                        case "dead_ready_at" -> soul.deadReadyAt(section.getLong(key));
                        case "voidborn_ready_at" -> soul.voidbornReadyAt(section.getLong(key));
                        case "exorcist_kills" -> soul.exorcistKills(section.getInt(key));
                        case "voidborn_kills" -> soul.voidbornKills(section.getInt(key));
                        case "demon_bloodlust_stacks" -> soul.demonBloodlustStacks(section.getInt(key));
                        case "selected_mob" -> soul.selectedMob(section.getString(key));
                        case "unlocked_mobs" -> soul.unlockedMobs().addAll(section.getStringList(key));
                        case "used_mobs" -> soul.usedMobs().addAll(section.getStringList(key));
                        default -> { }
                    }
                }
                souls.put(uuid, soul);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Skipping invalid player UUID in data.yml: " + id);
            }
        }
    }

    public void save() {
        YamlConfiguration output = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerSoul> entry : souls.entrySet()) {
            String path = "players." + entry.getKey();
            PlayerSoul soul = entry.getValue();
            output.set(path + ".type", soul.type() == null ? null : soul.type().name());
            output.set(path + ".soul_kills", soul.soulKills());
            output.set(path + ".berserk_unlocked", soul.berserkUnlocked());
            output.set(path + ".berserk_ready_at", soul.berserkReadyAt());
            output.set(path + ".dead_ready_at", soul.deadReadyAt());
            output.set(path + ".voidborn_ready_at", soul.voidbornReadyAt());
            output.set(path + ".exorcist_kills", soul.exorcistKills());
            output.set(path + ".voidborn_kills", soul.voidbornKills());
            output.set(path + ".demon_bloodlust_stacks", soul.demonBloodlustStacks());
            output.set(path + ".selected_mob", soul.selectedMob());
            output.set(path + ".unlocked_mobs", soul.unlockedMobs().stream().sorted().toList());
            output.set(path + ".used_mobs", soul.usedMobs().stream().sorted().toList());
        }
        try {
            output.save(file);
            data = output;
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save data.yml", ex);
        }
    }
}
