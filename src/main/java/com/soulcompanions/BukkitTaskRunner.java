package com.soulcompanions;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class BukkitTaskRunner {
    private BukkitTaskRunner() {
    }

    public static BukkitTask runRepeating(Plugin plugin, Runnable task, long delay, long period) {
        return plugin.getServer().getScheduler().runTaskTimer(plugin, task, delay, period);
    }
}
