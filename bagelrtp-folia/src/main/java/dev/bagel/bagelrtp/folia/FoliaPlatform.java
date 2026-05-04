package dev.bagel.bagelrtp.folia;

import dev.bagel.bagelrtp.backend.BackendPlatform;
import dev.bagel.bagelrtp.backend.CancellableTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

public final class FoliaPlatform implements BackendPlatform {
    private final JavaPlugin plugin;

    public FoliaPlatform(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public JavaPlugin plugin() {
        return plugin;
    }

    @Override
    public void runAsync(Runnable runnable) {
        Bukkit.getAsyncScheduler().runNow(plugin, task -> runnable.run());
    }

    @Override
    public void runEntity(Player player, Runnable runnable) {
        player.getScheduler().run(plugin, task -> runnable.run(), null);
    }

    @Override
    public CancellableTask runLaterEntity(Player player, long delayTicks, Runnable runnable) {
        ScheduledTask task = player.getScheduler().runDelayed(plugin, scheduledTask -> runnable.run(), null, delayTicks);
        return () -> {
            if (task != null) {
                task.cancel();
            }
        };
    }

    @Override
    public void runAt(Location location, Runnable runnable) {
        Bukkit.getRegionScheduler().run(plugin, location, task -> runnable.run());
    }

    @Override
    public CompletableFuture<Boolean> teleport(Player player, Location location) {
        return player.teleportAsync(location);
    }
}
