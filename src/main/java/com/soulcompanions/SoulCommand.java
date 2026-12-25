package com.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SoulCommand implements CommandExecutor, TabCompleter {
    private final SoulCompanionsPlugin plugin;

    public SoulCommand(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("give")) return give(sender, args);
        if (args.length > 0 && args[0].equalsIgnoreCase("reset")) return reset(sender, args);
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command requires a player, except /soul give and /soul reset.");
            return true;
        }
        if (!sender.hasPermission("soulcompanions.use")) {
            sender.sendMessage("§cYou do not have permission.");
            return true;
        }
        if (args.length == 0) {
            showStatus(player);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "info" -> showInfo(player);
            case "summon" -> summon(player, args);
            case "dismiss" -> plugin.mobSummoner().removeAll(player);
            default -> player.sendMessage("§eUse /soul, /soul info, /soul summon <mob>, or /soul dismiss.");
        }
        return true;
    }

    private boolean give(CommandSender sender, String[] args) {
        if (!sender.hasPermission("soulcompanions.admin")) {
            sender.sendMessage("§cYou do not have permission.");
            return true;
        }
        if (args.length != 3) {
            sender.sendMessage("§eUsage: /soul give <player> <alive|dead|reincarnated>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cThat player must be online.");
            return true;
        }
        CompanionType type = CompanionType.parse(args[2]);
        if (type == null) {
            sender.sendMessage("§cUnknown companion type.");
            return true;
        }
        plugin.assignSoul(target.getUniqueId(), type);
        sender.sendMessage("§aGave " + target.getName() + " a " + type.displayName() + " soul.");
        target.sendMessage("§aAn administrator assigned you a " + type.displayName() + " soul.");
        return true;
    }

    private boolean reset(CommandSender sender, String[] args) {
        if (!sender.hasPermission("soulcompanions.admin")) {
            sender.sendMessage("§cYou do not have permission.");
            return true;
        }
        if (args.length != 2) {
            sender.sendMessage("§eUsage: /soul reset <player>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cThat player must be online.");
            return true;
        }
        CompanionType type = plugin.randomType();
        plugin.assignSoul(target.getUniqueId(), type);
        sender.sendMessage("§aReset " + target.getName() + " to a random " + type.displayName() + " soul.");
        target.sendMessage("§aYour soul was reset. You are now " + type.displayName() + ".");
        return true;
    }

    private void showStatus(Player player) {
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        if (soul == null || !soul.hasSoul() || soul.type() == null) {
            player.sendMessage("§cSoul status: No soul. Use a Soul item to restore your companion.");
            return;
        }
        player.sendMessage("§dSoul status: §a" + soul.type().displayName());
        player.sendMessage("§7Ability: " + switch (soul.type()) {
            case ALIVE -> "Soul Steal";
            case DEAD -> "Undead Summoner";
            case REINCARNATED -> "Reincarnation Summoner (" + soul.unlockedMobs().size() + " unlocked)";
        });
    }

    private void showInfo(Player player) {
        player.sendMessage("§f§lSoul Companion Types");
        player.sendMessage("§fAlive §7- Steal the victim's soul when you kill a player.");
        player.sendMessage("§8Dead §7- Summon undead mobs; " + plugin.getConfig().getLong("dead_summon_cooldown", 10) + "s cooldown.");
        player.sendMessage("§dReincarnated §7- Unlock and summon mob types you kill.");
        player.sendMessage("§7Summons are limited to " + plugin.getConfig().getInt("max_mobs", 5) + " at once.");
    }

    private void summon(Player player, String[] args) {
        if (args.length != 2) {
            player.sendMessage("§eUsage: /soul summon <mob>");
            return;
        }
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        if (soul == null || !soul.hasSoul() || soul.type() == null) {
            player.sendMessage("§cYou have no soul and cannot summon.");
            return;
        }
        EntityType type;
        try {
            type = EntityType.valueOf(args[1].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            player.sendMessage("§cUnknown mob type.");
            return;
        }
        CompanionAbility ability = plugin.ability(soul.type());
        if (ability != null) ability.summon(player, type);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("info", "summon", "dismiss", "give", "reset").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return List.of("alive", "dead", "reincarnated").stream()
                    .filter(value -> value.startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("summon")) {
            List<String> candidates = new ArrayList<>();
            for (EntityType type : EntityType.values()) {
                if (type.isAlive() && type != EntityType.PLAYER) {
                    candidates.add(type.name().toLowerCase(Locale.ROOT));
                }
            }
            return candidates.stream().filter(value -> value.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }
}
