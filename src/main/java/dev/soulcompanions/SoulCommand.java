package dev.soulcompanions;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class SoulCommand implements CommandExecutor {
    private final SoulCompanionsPlugin plugin;

    public SoulCommand(SoulCompanionsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return showStatus(sender);
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "info" -> showInfo(sender);
            case "summon" -> selectMob(sender, args);
            case "dismiss" -> dismiss(sender);
            case "gui", "admin" -> openGui(sender);
            case "reload" -> reload(sender);
            case "give" -> give(sender, args);
            case "reset" -> reset(sender, args);
            default -> sender.sendMessage("§e/soul [info|summon <mob>|dismiss|give|reset|gui|admin|reload]");
        }
        return true;
    }

    private boolean showStatus(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command requires a player.");
            return true;
        }
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        String type = soul.type() == null ? "None" : soul.type().name();
        int needed = plugin.getConfig().getInt("berserk_kills_needed", 5);
        String berserk = soul.berserkUnlocked() ? "Unlocked permanently" : "Locked";
        player.sendMessage("§6Soul: §f" + type + " §7| Soul steals: " + soul.soulKills() + "/" + needed
                + " §7| Berserk: " + berserk);
        return true;
    }

    private void showInfo(CommandSender sender) {
        sender.sendMessage("§6SoulCompanions §7— abilities activate with §eSHIFT + F§7.");
        sender.sendMessage("§fAlive: §7Steal a soul by killing a soul-bearing player; unlock permanent Berserk after "
                + plugin.getConfig().getInt("berserk_kills_needed", 5) + " steals.");
        sender.sendMessage("§8Dead: §7Summon undead mobs with a 10-second default cooldown.");
        sender.sendMessage("§dReincarnated: §7Kill mobs to unlock their type, then summon it once.");
    }

    private void selectMob(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command requires a player.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage("§cUsage: /soul summon <mob>");
            return;
        }
        PlayerSoul soul = plugin.souls().get(player.getUniqueId());
        EntityType type = MobTypes.parse(args[1]);
        if (!MobTypes.isSummonable(type)) {
            player.sendMessage("§cUnknown or unsummonable mob type.");
            return;
        }
        if (soul.type() == SoulType.DEAD) {
            if (!MobTypes.isUndead(type)) {
                player.sendMessage("§cDead companions may select undead mobs only.");
                return;
            }
        } else if (soul.type() == SoulType.REINCARNATED) {
            if (!soul.unlockedMobs().contains(type.name())) {
                player.sendMessage("§cYou have not unlocked that mob. Kill one first.");
                return;
            }
            if (plugin.getConfig().getBoolean("reincarnated_spawn_once_only", true)
                    && soul.usedMobs().contains(type.name())) {
                player.sendMessage("§cYou already used that mob. Kill its type again to unlock it.");
                return;
            }
        } else {
            player.sendMessage("§cOnly Dead and Reincarnated companions can select summons.");
            return;
        }
        soul.selectedMob(type.name());
        plugin.souls().save();
        player.sendMessage("§aSHIFT + F will summon " + type.name().toLowerCase().replace('_', ' ') + ".");
    }

    private void dismiss(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command requires a player.");
            return;
        }
        plugin.summons().dismiss(player.getUniqueId());
        player.sendMessage("§aYour summoned mobs have been dismissed.");
    }

    private void openGui(CommandSender sender) {
        if (!sender.hasPermission("soulcompanions.admin")) {
            sender.sendMessage("§cYou do not have permission.");
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command requires a player.");
            return;
        }
        plugin.gui().open(player);
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("soulcompanions.admin")) {
            sender.sendMessage("§cYou do not have permission.");
            return;
        }
        plugin.reloadPluginConfig();
        sender.sendMessage("§aSoulCompanions refreshed! Changes applied without restart.");
    }

    private void give(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /soul give <player> <alive|dead|reincarnated>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        SoulType type;
        try {
            type = SoulType.parse(args[2]);
        } catch (IllegalArgumentException ex) {
            type = null;
        }
        if (target == null || type == null) {
            sender.sendMessage("§cPlayer must be online and type must be alive, dead, or reincarnated.");
            return;
        }
        plugin.setSoul(target, type);
        sender.sendMessage("§aGave " + type.name() + " soul to " + target.getName() + ".");
        target.sendMessage("§aYou received a " + type.name() + " soul.");
    }

    private void reset(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /soul reset <player>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer must be online.");
            return;
        }
        plugin.resetSoul(target);
        sender.sendMessage("§aReset SoulCompanions data for " + target.getName() + ".");
    }

    private boolean requireAdmin(CommandSender sender) {
        if (sender.hasPermission("soulcompanions.admin")) return true;
        sender.sendMessage("§cYou do not have permission.");
        return false;
    }
}
