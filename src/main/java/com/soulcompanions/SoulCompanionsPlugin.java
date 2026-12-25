package com.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public final class SoulCompanionsPlugin extends JavaPlugin {
    private final Map<UUID, PlayerSoul> souls = new HashMap<>();
    private final Map<CompanionType, CompanionAbility> abilities = new EnumMap<>(CompanionType.class);
    private final Random random = new Random();
    private SoulDataStore dataStore;
    private MobSummoner mobSummoner;
    private CompanionVisuals visuals;
    private NamespacedKey soulItemKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getDataFolder().mkdirs();
        dataStore = new SoulDataStore(this);
        dataStore.load();
        mobSummoner = new MobSummoner(this);
        visuals = new CompanionVisuals(this);
        soulItemKey = new NamespacedKey(this, "soul_item");

        abilities.put(CompanionType.ALIVE, new AliveCompanion(this));
        abilities.put(CompanionType.DEAD, new DeadCompanion(this));
        abilities.put(CompanionType.REINCARNATED, new ReincarnatedCompanion(this));

        getServer().getPluginManager().registerEvents(new SoulListener(this), this);
        SoulCommand command = new SoulCommand(this);
        getCommand("soul").setExecutor(command);
        getCommand("soul").setTabCompleter(command);
        registerSoulRecipe();
        for (var world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) mobSummoner.trackLoadedSummon(entity);
        }
        visuals.start();
        getLogger().info("SoulCompanions enabled.");
    }

    @Override
    public void onDisable() {
        if (visuals != null) visuals.stop();
        if (dataStore != null) dataStore.save();
    }

    public Map<UUID, PlayerSoul> souls() {
        return souls;
    }

    public MobSummoner mobSummoner() {
        return mobSummoner;
    }

    public CompanionVisuals visuals() {
        return visuals;
    }

    public CompanionAbility ability(CompanionType type) {
        return abilities.get(type);
    }

    public CompanionType randomType() {
        CompanionType[] values = CompanionType.values();
        return values[random.nextInt(values.length)];
    }

    public void saveSouls() {
        dataStore.save();
    }

    public void initializePlayer(UUID playerId) {
        if (souls.containsKey(playerId)) return;
        if (getConfig().getBoolean("random_type_on_first_join", true)) {
            souls.put(playerId, new PlayerSoul(randomType(), true));
        } else {
            souls.put(playerId, new PlayerSoul(null, false));
        }
        saveSouls();
    }

    public void assignSoul(UUID playerId, CompanionType type) {
        PlayerSoul soul = souls.computeIfAbsent(playerId, ignored -> new PlayerSoul(type, true));
        soul.setType(type);
        soul.setHasSoul(true);
        soul.setStolenFrom(null);
        soul.unlockedMobs().clear();
        saveSouls();
    }

    public ItemStack createSoulItem() {
        ItemStack item = new ItemStack(Material.ECHO_SHARD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§dSoul");
        meta.setLore(java.util.List.of("§7Right-click to restore a companion."));
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(soulItemKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isSoulItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        Byte marker = item.getItemMeta().getPersistentDataContainer().get(soulItemKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    private void registerSoulRecipe() {
        if (!getConfig().getBoolean("soul_crafting_recipe.enabled", true)) return;
        var section = getConfig().getConfigurationSection("soul_crafting_recipe");
        var shapeList = getConfig().getStringList("soul_crafting_recipe.shape");
        if (section == null || shapeList.size() != 3 || shapeList.stream().anyMatch(row -> row.length() != 3)) {
            getLogger().severe("Soul recipe must define exactly three rows of three characters.");
            return;
        }
        NamespacedKey key = new NamespacedKey(this, "soul");
        ShapedRecipe recipe = new ShapedRecipe(key, createSoulItem());
        recipe.shape(shapeList.toArray(String[]::new));
        var ingredients = section.getConfigurationSection("ingredients");
        if (ingredients == null) {
            getLogger().severe("Soul recipe has no ingredient mappings.");
            return;
        }
        for (String symbol : ingredients.getKeys(false)) {
            if (symbol.length() != 1) {
                getLogger().warning("Ignoring invalid soul recipe symbol: " + symbol);
                continue;
            }
            Material material = Material.matchMaterial(ingredients.getString(symbol, ""));
            if (material == null || !material.isItem()) {
                getLogger().severe("Invalid soul recipe ingredient: " + ingredients.getString(symbol));
                return;
            }
            recipe.setIngredient(symbol.charAt(0), material);
        }
        try {
            Bukkit.removeRecipe(key);
            Bukkit.addRecipe(recipe);
        } catch (IllegalArgumentException exception) {
            getLogger().severe("Could not register soul recipe: " + exception.getMessage());
        }
    }
}
