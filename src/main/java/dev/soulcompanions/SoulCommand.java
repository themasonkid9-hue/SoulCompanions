package dev.soulcompanions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class SoulCommand implements CommandExecutor, TabCompleter {
    private final SoulCompanionsPlugin plugin;

    public SoulCommand(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            if (args.length == 0 || !isAdminAction(args[0])) {
                sender.sendMessage("Only players can use this command.");
                return true;
            }
        }
        if (args.length == 0) {
            if (sender instanceof Player player) {
                showStatus(player);
            }
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "info" -> showInfo(sender);
            case "summon" -> summon(sender, args);
            case "dismiss" -> dismiss(sender);
            case "give" -> give(sender, args);
            case "reset" -> reset(sender, args);
            default -> sender.sendMessage("§eUsage: /soul [info|summon <mob>|dismiss|give|reset]");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> choices = new ArrayList<>(List.of("info", "summon", "dismiss"));
            if (sender.hasPermission("soulcompanions.admin")) {
                choices.addAll(List.of("give", "reset"));
            }
            return prefix(choices, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("summon")
                && sender instanceof Player player) {
            PlayerSoulData data = plugin.playerData(player);
            return prefix(data.type() == CompanionType.DEAD
                            ? java.util.Arrays.stream(EntityType.values())
                                    .filter(CompanionManager::isUndead).map(EntityType::name).toList()
                            : data.unlockedMobs().stream().map(EntityType::name).toList(),
                    args[1]);
        }
        if (sender.hasPermission("soulcompanions.admin") && args.length == 2
                && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("reset"))) {
            return prefix(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }
        if (sender.hasPermission("soulcompanions.admin") && args.length == 3
                && args[0].equalsIgnoreCase("give")) {
            return prefix(java.util.Arrays.stream(CompanionType.values())
                    .map(type -> type.name().toLowerCase(Locale.ROOT)).toList(), args[2]);
        }
        return List.of();
    }

    private void showStatus(Player player) {
        PlayerSoulData data = plugin.playerData(player);
        player.sendMessage("§bCompanion: §f" + (data.hasSoul() ? data.type().displayName() : "None"));
        player.sendMessage("§bSoul kills: §f" + data.soulKills());
        player.sendMessage("§bBerserk unlocked: " + (data.berserkUnlocked() ? "§aYes" : "§cNo"));
        if (!data.hasSoul()) {
            player.sendMessage("§cYou have no soul or companion. Use a Soul item to restore one.");
            return;
        }
        if (data.type() == CompanionType.REINCARNATED) {
            player.sendMessage("§bUnlocked summons: §f"
                    + data.unlockedMobs().stream().map(EntityType::name).sorted().collect(Collectors.joining(", ")));
        }
    }

    private void showInfo(CommandSender sender) {
        sender.sendMessage("§6SoulCompanions §7— all abilities activate with " +
                (plugin.getConfig().getBoolean("abilities.require_sneaking", true) ? "§fSHIFT + F" : "§fF") + "§7.");
        sender.sendMessage("§fAlive§7: steal souls from player kills; unlock permanent Berserk after "
                + plugin.getConfig().getInt("berserk_kills_needed", 5) + " soul kills.");
        sender.sendMessage("§fDead§7: summon undead mobs; cooldown "
                + plugin.getConfig().getInt("dead_summon_cooldown", 10) + " seconds.");
        sender.sendMessage("§fReincarnated§7: kill mobs to unlock their type, then summon it.");
        sender.sendMessage("§7All summons share a capacity of " + plugin.getConfig().getInt("max_mobs", 5) + ".");
    }

    private void summon(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can choose a summon.");
            return;
        }
        if (args.length != 2) {
            sender.sendMessage("§eUsage: /soul summon <mob>");
            return;
        }
        PlayerSoulData data = plugin.playerData(player);
        if (!data.hasSoul() || (data.type() != CompanionType.DEAD && data.type() != CompanionType.REINCARNATED)) {
            sender.sendMessage("§cOnly Dead and Reincarnated companions can choose a summon.");
            return;
        }
        EntityType type;
        try {
            type = EntityType.valueOf(args[1].toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException exception) {
            sender.sendMessage("§cUnknown mob type.");
            return;
        }
        if (data.type() == CompanionType.DEAD && !CompanionManager.isUndead(type)) {
            sender.sendMessage("§cDead companions can summon undead mobs only.");
            return;
        }
        if (data.type() == CompanionType.REINCARNATED && !data.unlockedMobs().contains(type)) {
            sender.sendMessage("§cYou have not unlocked that mob. Kill one first.");
            return;
        }
        if (!type.isAlive() || !type.isSpawnable() || type == EntityType.PLAYER) {
            sender.sendMessage("§cThat entity cannot be summoned.");
            return;
        }
        data.setSelectedMob(type);
        plugin.savePlayer(player.getUniqueId(), data);
        sender.sendMessage("§aSelected " + type.name() + " for SHIFT + F.");
    }

    private void dismiss(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can dismiss summons.");
            return;
        }
        plugin.companions().dismissSummons(player.getUniqueId());
        sender.sendMessage("§aAll of your summoned mobs have been dismissed.");
    }

    private void give(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        if (args.length != 3) {
            sender.sendMessage("§eUsage: /soul give <player> <alive|dead|reincarnated>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cThat player must be online.");
            return;
        }
        CompanionType type;
        try {
            type = CompanionType.parse(args[2]);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage("§cType must be alive, dead, or reincarnated.");
            return;
        }
        PlayerSoulData data = plugin.playerData(target);
        data.setType(type);
        plugin.savePlayer(target.getUniqueId(), data);
        plugin.companions().refreshCompanion(target);
        sender.sendMessage("§aGave " + type.displayName() + " companion to " + target.getName() + ".");
    }

    private void reset(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        if (args.length != 2) {
            sender.sendMessage("§eUsage: /soul reset <player>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cThat player must be online.");
            return;
        }
        PlayerSoulData data = plugin.playerData(target);
        data.setType(null);
        data.setSoulKills(0);
        data.setBerserkUnlocked(false);
        data.unlockedMobs().clear();
        data.setSelectedMob(null);
        plugin.savePlayer(target.getUniqueId(), data);
        plugin.companions().dismissSummons(target.getUniqueId());
        plugin.companions().removeCompanion(target.getUniqueId());
        sender.sendMessage("§aReset SoulCompanions data for " + target.getName() + ".");
    }

    private boolean requireAdmin(CommandSender sender) {
        if (!sender.hasPermission("soulcompanions.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return false;
        }
        return true;
    }

    private boolean isAdminAction(String action) {
        return action.equalsIgnoreCase("give") || action.equalsIgnoreCase("reset");
    }

    private List<String> prefix(List<String> values, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return values.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
