package dev.soulcompanions;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;

public final class SoulDataStore {
    private final File file;
    private final YamlConfiguration data;

    public SoulDataStore(File file) {
        this.file = file;
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public boolean contains(UUID uuid) {
        return data.contains("players." + uuid);
    }

    public PlayerSoulData load(UUID uuid) {
        String path = "players." + uuid;
        PlayerSoulData result = new PlayerSoulData();
        String type = data.getString(path + ".type");
        if (type != null) {
            try {
                result.setType(CompanionType.parse(type));
            } catch (IllegalArgumentException ignored) {
                result.setType(null);
            }
        }
        result.setSoulKills(data.getInt(path + ".soul_kills"));
        result.setBerserkUnlocked(data.getBoolean(path + ".berserk_unlocked"));
        for (String value : data.getStringList(path + ".unlocked_mobs")) {
            try {
                result.unlockedMobs().add(EntityType.valueOf(value));
            } catch (IllegalArgumentException ignored) {
                // Ignore entity types removed or renamed by a future server version.
            }
        }
        String selected = data.getString(path + ".selected_mob");
        if (selected != null) {
            try {
                result.setSelectedMob(EntityType.valueOf(selected));
            } catch (IllegalArgumentException ignored) {
                result.setSelectedMob(null);
            }
        }
        return result;
    }

    public void save(UUID uuid, PlayerSoulData player) {
        String path = "players." + uuid;
        data.set(path + ".type", player.type() == null ? null : player.type().name());
        data.set(path + ".soul_kills", player.soulKills());
        data.set(path + ".berserk_unlocked", player.berserkUnlocked());
        data.set(path + ".unlocked_mobs",
                player.unlockedMobs().stream().map(EntityType::name).sorted().toList());
        data.set(path + ".selected_mob",
                player.selectedMob() == null ? null : player.selectedMob().name());
        saveFile();
    }

    public void saveAll(Iterable<java.util.Map.Entry<UUID, PlayerSoulData>> players) {
        for (var entry : players) {
            String path = "players." + entry.getKey();
            PlayerSoulData player = entry.getValue();
            data.set(path + ".type", player.type() == null ? null : player.type().name());
            data.set(path + ".soul_kills", player.soulKills());
            data.set(path + ".berserk_unlocked", player.berserkUnlocked());
            data.set(path + ".unlocked_mobs",
                    player.unlockedMobs().stream().map(EntityType::name).sorted().toList());
            data.set(path + ".selected_mob",
                    player.selectedMob() == null ? null : player.selectedMob().name());
        }
        saveFile();
    }

    private void saveFile() {
        try {
            data.save(file);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save SoulCompanions data.yml", exception);
        }
    }
}
