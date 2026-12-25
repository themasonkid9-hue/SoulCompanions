package dev.soulcompanions;

import dev.soulcompanions.ability.ConsumerAbility;
import dev.soulcompanions.ability.CorpseAbility;
import dev.soulcompanions.ability.DemonAbility;
import dev.soulcompanions.ability.ExorcistAbility;
import dev.soulcompanions.ability.VoidbornAbility;
import dev.soulcompanions.ability.WitchAbility;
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
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.block.Action;

import java.util.Random;
import java.util.UUID;
import java.util.logging.Level;

public final class SoulCompanionsPlugin extends org.bukkit.plugin.java.JavaPlugin implements Listener {
    private final Random random = new Random();
    private NamespacedKey soulItemKey;
    private NamespacedKey recipeKey;
    private SoulDataStore souls;
    private CompanionManager companions;
    private SummonManager summons;
    private SoulConfigGui gui;
    private ConsumerAbility consumerAbility;
    private CorpseAbility corpseAbility;
    private WitchAbility witchAbility;
    private ExorcistAbility exorcistAbility;
    private VoidbornAbility voidbornAbility;
    private DemonAbility demonAbility;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        soulItemKey = new NamespacedKey(this, "soul_item");
        recipeKey = new NamespacedKey(this, "soul_recipe");
        souls = new SoulDataStore(this);
        companions = new CompanionManager(this);
        summons = new SummonManager(this);
        gui = new SoulConfigGui(this);
        consumerAbility = new ConsumerAbility(this);
        corpseAbility = new CorpseAbility(this);
        witchAbility = new WitchAbility(this);
        exorcistAbility = new ExorcistAbility(this);
        voidbornAbility = new VoidbornAbility(this);
        demonAbility = new DemonAbility(this);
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

    public void setSoul(Player player, SoulType type) {
        PlayerSoul soul = souls.get(player.getUniqueId());
        if (type != SoulType.DEMON) {
            demonAbility.resetBloodlust(player);
        }
        soul.type(type);
        if (type == SoulType.DEMON) demonAbility.applyBloodlust(player);
        companions.update(player);
        souls.save();
    }

    public void resetSoul(Player player) {
        souls.get(player.getUniqueId()).reset();
        summons.dismiss(player.getUniqueId());
        demonAbility.resetBloodlust(player);
        companions.remove(player.getUniqueId());
        souls.save();
    }

    public boolean spawnOwned(Player owner, EntityType type, int lifetimeSeconds) {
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
        summons.markOwned(entity, owner.getUniqueId(), lifetimeSeconds);
        living.setRemoveWhenFarAway(false);
        return true;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        registerSoulRecipe();
        companions.refresh();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (souls.get(player.getUniqueId()).type() == SoulType.DEMON) {
                demonAbility.applyBloodlust(player);
            }
        }
        souls.save();
    }

    public boolean isEnemy(Player owner, LivingEntity target) {
        if (!target.isValid() || target.isDead() || target == owner) return false;
        if (target instanceof Player player) return !player.equals(owner);
        return summons.owner(target) == null && target instanceof org.bukkit.entity.Monster;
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
        Bukkit.getScheduler().runTask(this, () -> {
            companions.update(player);
            if (souls.get(player.getUniqueId()).type() == SoulType.DEMON) demonAbility.applyBloodlust(player);
        });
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
        Bukkit.getScheduler().runTask(this, () -> {
            Player player = event.getPlayer();
            if (souls.get(player.getUniqueId()).type() == SoulType.DEMON) {
                demonAbility.applyBloodlust(player);
            } else demonAbility.resetBloodlust(player);
            companions.update(player);
        });
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        if (souls.get(event.getPlayer().getUniqueId()).type() == SoulType.DEMON) {
            Bukkit.getScheduler().runTask(this, () -> demonAbility.applyBloodlust(event.getPlayer()));
        }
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
            case ALIVE -> { if (getConfig().getBoolean("abilities.alive_berserk_shift_f", true)) consumerAbility.activate(player); }
            case DEAD -> { if (getConfig().getBoolean("abilities.dead_summon_shift_f", true)) corpseAbility.activate(player); }
            case REINCARNATED -> { if (getConfig().getBoolean("abilities.reincarnated_summon_shift_f", true)) witchAbility.activate(player); }
            case EXORCIST -> { if (getConfig().getBoolean("abilities.exorcist_shift_f", true)) exorcistAbility.activate(player); }
            case VOIDBORN -> { if (getConfig().getBoolean("abilities.voidborn_shift_f", true)) voidbornAbility.activate(player); }
            case DEMON -> { if (getConfig().getBoolean("abilities.demon_shift_f", true)) demonAbility.activate(player); }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        companions.remove(victim.getUniqueId());
        PlayerSoul victimSoul = souls.get(victim.getUniqueId());
        SoulType victimType = victimSoul.type();
        Player killer = victim.getKiller();
        boolean stolen = false;
        boolean bloodlustReset = false;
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
        if (killer != null && !killer.equals(victim)) {
            PlayerSoul killerSoul = souls.get(killer.getUniqueId());
            switch (killerSoul.type() == null ? SoulType.ALIVE : killerSoul.type()) {
                case EXORCIST -> killerSoul.addExorcistKill();
                case VOIDBORN -> killerSoul.addVoidbornKill();
                case DEMON -> {
                    int perKill = Math.max(1, getConfig().getInt("demon_bloodlust_hearts_per_drain", 1));
                    int max = Math.max(0, getConfig().getInt("demon_bloodlust_max_hearts", 10));
                    for (int i = 0; i < perKill; i++) killerSoul.addDemonBloodlustStack(max);
                    demonAbility.applyBloodlust(killer);
                }
                default -> { }
            }
        }
        if (!stolen && getConfig().getBoolean("lose_soul_on_natural_death", false)
                && victimSoul.type() != null) {
            victimSoul.type(null);
            companions.remove(victim.getUniqueId());
        }
        if (getConfig().getBoolean("demon_reset_on_death", true)
                && victimType == SoulType.DEMON) {
            victimSoul.demonBloodlustStacks(0);
            bloodlustReset = true;
        }
        if (stolen || getConfig().getBoolean("lose_soul_on_natural_death", false)
                || killer != null || bloodlustReset) souls.save();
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
        if (targetOwner != null && targetOwner.equals(sourceOwner)) {
            event.setCancelled(true);
        }
    }

    private UUID ownerOfDamager(Entity damager) {
        UUID owner = summons.owner(damager);
        if (owner != null) return owner;
        if (damager instanceof Player player) return player.getUniqueId();
        if (damager instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Entity shooter) {
            if (shooter instanceof Player player) return player.getUniqueId();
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
