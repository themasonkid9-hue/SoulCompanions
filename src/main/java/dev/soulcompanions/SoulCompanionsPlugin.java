package dev.soulcompanions;

import dev.soulcompanions.ability.AliveAbility;
import dev.soulcompanions.ability.CompanionAbility;
import dev.soulcompanions.ability.DeadAbility;
import dev.soulcompanions.ability.ReincarnatedAbility;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;

public final class SoulCompanionsPlugin extends JavaPlugin {
    private final Map<UUID, PlayerSoulData> players = new HashMap<>();
    private final Map<UUID, Long> deadSummonCooldowns = new HashMap<>();
    private final Map<CompanionType, CompanionAbility> abilities = new EnumMap<>(CompanionType.class);
    private SoulDataStore dataStore;
    private CompanionManager companions;
    private SoulItem soulItem;
    private NamespacedKey summonOwnerKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dataStore = new SoulDataStore(new java.io.File(getDataFolder(), "data.yml"));
        soulItem = new SoulItem(this);
        summonOwnerKey = new NamespacedKey(this, "summon_owner");
        companions = new CompanionManager(this);
        abilities.put(CompanionType.ALIVE, new AliveAbility());
        abilities.put(CompanionType.DEAD, new DeadAbility());
        abilities.put(CompanionType.REINCARNATED, new ReincarnatedAbility());
        getServer().getPluginManager().registerEvents(new SoulListener(this), this);
        SoulCommand command = new SoulCommand(this);
        getCommand("soul").setExecutor(command);
        getCommand("soul").setTabCompleter(command);
        registerSoulRecipe();
        for (Player player : getServer().getOnlinePlayers()) {
            if (loadOrCreatePlayer(player.getUniqueId()).hasSoul()) {
                companions.showCompanion(player);
            }
        }
        getLogger().info("SoulCompanions enabled.");
    }

    @Override
    public void onDisable() {
        if (dataStore != null) {
            dataStore.saveAll(players.entrySet());
        }
        if (companions != null) {
            for (Player player : getServer().getOnlinePlayers()) {
                companions.removeCompanion(player.getUniqueId());
            }
        }
    }

    public PlayerSoulData playerData(Player player) {
        return loadOrCreatePlayer(player.getUniqueId());
    }

    public PlayerSoulData playerData(UUID uuid) {
        return loadOrCreatePlayer(uuid);
    }

    public PlayerSoulData loadOrCreatePlayer(UUID uuid) {
        PlayerSoulData existing = players.get(uuid);
        if (existing != null) {
            return existing;
        }
        boolean firstJoin = !dataStore.contains(uuid);
        PlayerSoulData loaded = dataStore.load(uuid);
        if (firstJoin && getConfig().getBoolean("random_type_on_first_join", true)) {
            CompanionType[] values = CompanionType.values();
            loaded.setType(values[java.util.concurrent.ThreadLocalRandom.current().nextInt(values.length)]);
        }
        players.put(uuid, loaded);
        if (firstJoin) {
            savePlayer(uuid, loaded);
        }
        return loaded;
    }

    public void savePlayer(UUID uuid, PlayerSoulData data) {
        dataStore.save(uuid, data);
    }

    public CompanionManager companions() {
        return companions;
    }

    public SoulItem soulItem() {
        return soulItem;
    }

    public NamespacedKey summonOwnerKey() {
        return summonOwnerKey;
    }

    public void activateAbility(Player player, PlayerSoulData data) {
        abilities.get(data.type()).activate(this, player);
    }

    public boolean isAbilityEnabled(CompanionType type) {
        if (!getConfig().getBoolean("abilities.shift_f_enabled", true)) {
            return false;
        }
        return switch (type) {
            case ALIVE -> getConfig().getBoolean("abilities.alive_berserk_shift_f", true);
            case DEAD -> getConfig().getBoolean("abilities.dead_summon_shift_f", true);
            case REINCARNATED -> getConfig().getBoolean("abilities.reincarnated_summon_shift_f", true);
        };
    }

    public void activateBerserk(Player player) {
        PlayerSoulData data = playerData(player);
        if (!data.berserkUnlocked()) {
            player.sendMessage("§cBerserk is locked. Take " + getConfig().getInt("berserk_kills_needed", 5)
                    + " player souls to unlock it.");
            return;
        }
        int duration = Math.max(1, getConfig().getInt("berserk_duration_seconds", 3)) * 20;
        int level = Math.max(0, getConfig().getInt("berserk_strength_level", 3) - 1);
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, level, false, false, true));
        player.sendMessage("§cBerserk activated!");
    }

    public void activateDeadSummon(Player player) {
        long now = System.currentTimeMillis();
        long readyAt = deadSummonCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now < readyAt) {
            player.sendMessage("§cSummon cooldown: " + ((readyAt - now + 999) / 1000) + "s.");
            return;
        }
        EntityType type = playerData(player).selectedMob();
        if (type == null) {
            type = EntityType.ZOMBIE;
        }
        if (!CompanionManager.isUndead(type)) {
            player.sendMessage("§cChoose an undead mob with /soul summon <mob>.");
            return;
        }
        if (spawnSummon(player, type)) {
            deadSummonCooldowns.put(player.getUniqueId(),
                    now + Math.max(0, getConfig().getInt("dead_summon_cooldown", 10)) * 1000L);
        }
    }

    public void activateReincarnatedSummon(Player player) {
        PlayerSoulData data = playerData(player);
        EntityType type = data.selectedMob();
        if (type == null || !data.unlockedMobs().contains(type)) {
            type = data.unlockedMobs().stream().sorted(java.util.Comparator.comparing(EntityType::name))
                    .findFirst().orElse(null);
        }
        if (type == null) {
            player.sendMessage("§cNo mobs unlocked. Kill a mob to learn its summon.");
            return;
        }
        spawnSummon(player, type);
    }

    public boolean spawnSummon(Player player, EntityType type) {
        if (companions.ownedSummonCount(player.getUniqueId()) >= getConfig().getInt("max_mobs", 5)) {
            player.sendMessage("§cMax capacity reached (" + getConfig().getInt("max_mobs", 5) + "/"
                    + getConfig().getInt("max_mobs", 5) + ")");
            return false;
        }
        if (!type.isAlive() || !type.isSpawnable() || type == EntityType.PLAYER) {
            player.sendMessage("§cThat entity cannot be summoned.");
            return false;
        }
        try {
            Entity entity = player.getWorld().spawnEntity(player.getLocation().add(
                    player.getLocation().getDirection().normalize().multiply(2)), type);
            if (!(entity instanceof LivingEntity living)) {
                entity.remove();
                player.sendMessage("§cThat entity cannot be summoned.");
                return false;
            }
            companions.markSummon(living, player);
            if (living instanceof Mob mob) {
                Player target = player.getWorld().getPlayers().stream()
                        .filter(candidate -> !candidate.getUniqueId().equals(player.getUniqueId()))
                        .filter(candidate -> candidate.getLocation().distanceSquared(player.getLocation()) <= 16 * 16)
                        .findFirst().orElse(null);
                mob.setTarget(target);
            }
            player.sendMessage("§aSummoned " + type.name() + ".");
            return true;
        } catch (IllegalArgumentException exception) {
            player.sendMessage("§cThat entity cannot be summoned on this server.");
            return false;
        }
    }

    private void registerSoulRecipe() {
        if (!getConfig().getBoolean("soul_crafting_recipe.enabled", true)) {
            return;
        }
        var shape = getConfig().getStringList("soul_crafting_recipe.shape");
        if (shape.size() != 3 || shape.stream().anyMatch(row -> row.length() != 3)) {
            getLogger().warning("Soul recipe shape must contain exactly three rows of three characters.");
            return;
        }
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, "soul"), soulItem.create());
        recipe.shape(shape.toArray(String[]::new));
        var ingredients = getConfig().getConfigurationSection("soul_crafting_recipe.ingredients");
        if (ingredients == null) {
            getLogger().warning("Soul recipe ingredients are missing.");
            return;
        }
        for (String symbol : ingredients.getKeys(false)) {
            if (symbol.length() != 1) {
                getLogger().warning("Ignoring invalid soul recipe ingredient key: " + symbol);
                continue;
            }
            Material material = Material.matchMaterial(ingredients.getString(symbol, ""));
            if (material == null || material.isAir()) {
                getLogger().warning("Ignoring unknown soul recipe material for key " + symbol);
                continue;
            }
            recipe.setIngredient(symbol.charAt(0), material);
        }
        getServer().addRecipe(recipe);
    }
}
