package dev.bagel.bagelrtp.backend;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

public interface BackendPlatform {
    JavaPlugin plugin();

    void runAsync(Runnable runnable);

    void runEntity(Player player, Runnable runnable);

    CancellableTask runLaterEntity(Player player, long delayTicks, Runnable runnable);

    void runAt(Location location, Runnable runnable);

    CompletableFuture<Boolean> teleport(Player player, Location location);
}
