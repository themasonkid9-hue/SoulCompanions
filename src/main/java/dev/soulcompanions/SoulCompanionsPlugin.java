package dev.soulcompanions;

import dev.soulcompanions.ability.AliveAbility;
import dev.soulcompanions.ability.DeadAbility;
import dev.soulcompanions.ability.ReincarnatedAbility;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.block.Action;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Level;

public final class SoulCompanionsPlugin extends org.bukkit.plugin.java.JavaPlugin implements Listener {
    private final Random random = new Random();
    private final Map<UUID, Long> deadReadyAt = new HashMap<>();
    private NamespacedKey soulItemKey;
    private NamespacedKey recipeKey;
    private SoulDataStore souls;
    private CompanionManager companions;
    private SummonManager summons;
    private SoulConfigGui gui;
    private AliveAbility aliveAbility;
    private DeadAbility deadAbility;
    private ReincarnatedAbility reincarnatedAbility;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        soulItemKey = new NamespacedKey(this, "soul_item");
        recipeKey = new NamespacedKey(this, "soul_recipe");
        souls = new SoulDataStore(this);
        companions = new CompanionManager(this);
        summons = new SummonManager(this);
        gui = new SoulConfigGui(this);
        aliveAbility = new AliveAbility(this);
        deadAbility = new DeadAbility(this);
        reincarnatedAbility = new ReincarnatedAbility(this);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(gui, this);
        getCommand("soul").setExecutor(new SoulCommand(this));
        registerSoulRecipe();
        companions.start();
        summons.start();
    }

    @Override
    public void onDisable() {
        if (souls != null) souls.save();
        if (companions != null) companions.stop();
        if (summons != null) summons.stop();
        if (recipeKey != null) Bukkit.removeRecipe(recipeKey);
    }

    public SoulDataStore souls() { return souls; }
    public CompanionManager getCompanions() { return companions; }
    public SummonManager summons() { return summons; }
    public SoulConfigGui gui() { return gui; }

    public long deadReadyAt(UUID playerId) {
        return deadReadyAt.getOrDefault(playerId, 0L);
    }

    public void setDeadReadyAt(UUID playerId, long readyAt) {
        deadReadyAt.put(playerId, readyAt);
    }

    public void setSoul(Player player, SoulType type) {
        souls.get(player.getUniqueId()).type(type);
        companions.update(player);
        souls.save();
    }

    public void resetSoul(Player player) {
        souls.get(player.getUniqueId()).reset();
        summons.dismiss(player.getUniqueId());
        deadReadyAt.remove(player.getUniqueId());
        companions.remove(player.getUniqueId());
        souls.save();
    }

    public boolean spawnOwned(Player owner, EntityType type) {
        if (!MobTypes.isSummonable(type)) {
            owner.sendMessage("§cThat entity cannot be summoned.");
            return false;
        }
        Entity entity = owner.getWorld().spawnEntity(owner.getLocation().add(1, 0, 0), type);
        if (!(entity instanceof LivingEntity living)) {
            entity.remove();
            owner.sendMessage("§cThat entity cannot be controlled as a summon.");
            return false;
        }
        summons.markOwned(entity, owner.getUniqueId());
        living.setRemoveWhenFarAway(false);
        return true;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        registerSoulRecipe();
        companions.refresh();
    }

    public ItemStack createSoulItem() {
        ItemStack item = new ItemStack(Material.ECHO_SHARD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§dSoul");
        meta.setLore(java.util.List.of("§7Right-click to receive a random soul companion."));
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(soulItemKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private void registerSoulRecipe() {
        Bukkit.removeRecipe(recipeKey);
        java.util.List<String> shape = getConfig().getStringList("soul_recipe.shape");
        if (shape.size() != 3 || shape.stream().anyMatch(row -> row.length() != 3)) {
            getLogger().warning("soul_recipe.shape must contain exactly three rows of three characters.");
            return;
        }
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, createSoulItem());
        recipe.shape(shape.toArray(String[]::new));
        var ingredients = getConfig().getConfigurationSection("soul_recipe.ingredients");
        if (ingredients == null) {
            getLogger().warning("soul_recipe.ingredients is missing; Soul recipe was not registered.");
            return;
        }
        for (String row : shape) {
            for (char symbol : row.toCharArray()) {
                if (symbol != ' ' && !ingredients.contains(String.valueOf(symbol))) {
                    getLogger().warning("Missing soul recipe ingredient for key " + symbol + ".");
                    return;
                }
            }
        }
        for (String symbol : ingredients.getKeys(false)) {
            if (symbol.length() != 1 || !shape.stream().anyMatch(row -> row.contains(symbol))) continue;
            Material material = Material.matchMaterial(ingredients.getString(symbol, ""));
            if (material == null || material.isAir()) {
                getLogger().warning("Invalid soul recipe material for key " + symbol + ".");
                return;
            }
            recipe.setIngredient(symbol.charAt(0), material);
        }
        try {
            Bukkit.addRecipe(recipe);
        } catch (IllegalStateException ex) {
            getLogger().log(Level.WARNING, "Could not register the Soul crafting recipe.", ex);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean firstJoin = !souls.contains(player.getUniqueId());
        PlayerSoul soul = souls.get(player.getUniqueId());
        if (soul.type() == null && firstJoin
                && getConfig().getBoolean("random_type_on_first_join", true)) {
            soul.type(SoulType.values()[random.nextInt(SoulType.values().length)]);
            player.sendMessage("§dYour soul companion is " + soul.type().name() + ".");
        }
        if (firstJoin) souls.save();
        Bukkit.getScheduler().runTask(this, () -> companions.update(player));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        companions.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        companions.update(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(this, () -> companions.update(event.getPlayer()));
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        boolean sneaking = player.isSneaking();
        boolean requireSneaking = getConfig().getBoolean("abilities.require_sneaking", true);
        boolean shouldTrigger = getConfig().getBoolean("abilities.shift_f_enabled", true)
                && (!requireSneaking || sneaking);
        if (getConfig().getBoolean("abilities.cancel_hand_swap", true) && sneaking) {
            event.setCancelled(true);
        }
        if (!shouldTrigger) return;
        event.setCancelled(true);
        PlayerSoul soul = souls.get(player.getUniqueId());
        if (soul.type() == null) {
            player.sendMessage("§cYou have no soul. Use a Soul item to gain a companion.");
            return;
        }
        switch (soul.type()) {
            case ALIVE -> {
                if (getConfig().getBoolean("abilities.alive_berserk_shift_f", true)) aliveAbility.activate(player);
            }
            case DEAD -> {
                if (getConfig().getBoolean("abilities.dead_summon_shift_f", true)) deadAbility.activate(player);
            }
            case REINCARNATED -> {
                if (getConfig().getBoolean("abilities.reincarnated_summon_shift_f", true)) reincarnatedAbility.activate(player);
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        companions.remove(victim.getUniqueId());
        PlayerSoul victimSoul = souls.get(victim.getUniqueId());
        Player killer = victim.getKiller();
        boolean stolen = false;
        if (killer != null && !killer.equals(victim) && victimSoul.type() != null
                && souls.get(killer.getUniqueId()).type() == SoulType.ALIVE) {
            PlayerSoul killerSoul = souls.get(killer.getUniqueId());
            victimSoul.type(null);
            companions.remove(victim.getUniqueId());
            killerSoul.addSoulKill();
            int needed = Math.max(1, getConfig().getInt("berserk_kills_needed", 5));
            if (!killerSoul.berserkUnlocked() && killerSoul.soulKills() >= needed) {
                killerSoul.berserkUnlocked(true);
                killer.sendMessage("§aYou have unlocked BERSERK MODE permanently!");
            } else {
                killer.sendMessage("§aSoul stolen! Progress: " + killerSoul.soulKills() + "/" + needed + ".");
            }
            stolen = true;
        }
        if (!stolen && getConfig().getBoolean("lose_soul_on_natural_death", false)
                && victimSoul.type() != null) {
            victimSoul.type(null);
            companions.remove(victim.getUniqueId());
        }
        if (stolen || getConfig().getBoolean("lose_soul_on_natural_death", false)) souls.save();
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        EntityType killedType = event.getEntity().getType();
        if (!MobTypes.isSummonable(killedType)) return;
        UUID killerId = event.getEntity().getKiller() == null ? null : event.getEntity().getKiller().getUniqueId();
        if (killerId == null && event.getEntity().getLastDamageCause() instanceof EntityDamageByEntityEvent damage) {
            killerId = ownerOfDamager(damage.getDamager());
        }
        if (killerId == null) return;
        PlayerSoul soul = souls.get(killerId);
        if (soul.type() != SoulType.REINCARNATED) return;
        soul.unlockedMobs().add(killedType.name());
        soul.usedMobs().remove(killedType.name());
        Player player = Bukkit.getPlayer(killerId);
        if (player != null) player.sendMessage("§dUnlocked mob type: " + killedType.name().toLowerCase().replace('_', ' ') + ".");
        souls.save();
    }

    @EventHandler
    public void onOwnedMobTarget(EntityTargetLivingEntityEvent event) {
        UUID ownerId = summons.owner(event.getEntity());
        if (ownerId == null || event.getTarget() == null) return;
        if (event.getTarget().getUniqueId().equals(ownerId)
                || ownerId.equals(summons.owner(event.getTarget()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onOwnedMobDamage(EntityDamageByEntityEvent event) {
        UUID sourceOwner = ownerOfDamager(event.getDamager());
        if (sourceOwner != null && (event.getEntity().getUniqueId().equals(sourceOwner)
                || sourceOwner.equals(summons.owner(event.getEntity())))) {
            event.setCancelled(true);
            return;
        }
        UUID targetOwner = summons.owner(event.getEntity());
        if (targetOwner != null && event.getDamager().getUniqueId().equals(targetOwner)) {
            event.setCancelled(true);
        }
    }

    private UUID ownerOfDamager(Entity damager) {
        UUID owner = summons.owner(damager);
        if (owner != null) return owner;
        if (damager instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Entity shooter) {
            return summons.owner(shooter);
        }
        return null;
    }

    @EventHandler
    public void onSoulUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()
                || !item.getItemMeta().getPersistentDataContainer().has(soulItemKey, PersistentDataType.BYTE)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        PlayerSoul soul = souls.get(player.getUniqueId());
        if (soul.type() != null) {
            player.sendMessage("§cYou already have a soul companion.");
            return;
        }
        soul.type(SoulType.values()[random.nextInt(SoulType.values().length)]);
        if (item.getAmount() <= 1) {
            if (event.getHand() == EquipmentSlot.OFF_HAND) player.getInventory().setItemInOffHand(null);
            else player.getInventory().setItemInMainHand(null);
        } else {
            item.setAmount(item.getAmount() - 1);
        }
        companions.update(player);
        souls.save();
        player.sendMessage("§dYou gained a " + soul.type().name() + " soul companion!");
    }

    @EventHandler
    public void onGuiClickProtection(InventoryClickEvent event) {
        if (event.getView().getTitle().equals("SoulCompanions Config")
                && !event.getWhoClicked().hasPermission("soulcompanions.admin")) {
            event.setCancelled(true);
        }
    }
}
