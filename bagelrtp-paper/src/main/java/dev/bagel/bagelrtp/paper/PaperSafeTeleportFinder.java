package dev.bagel.bagelrtp.paper;

import dev.bagel.bagelrtp.backend.SafeLocationUtil;
import dev.bagel.bagelrtp.backend.SafeTeleportFinder;
import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import dev.bagel.bagelrtp.common.config.RtpTarget;
import dev.bagel.bagelrtp.common.config.ServerConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;

public final class PaperSafeTeleportFinder implements SafeTeleportFinder {
    private final JavaPlugin plugin;

    public PaperSafeTeleportFinder(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void find(Player player, BagelRtpConfig config, ServerConfig serverConfig, Consumer<Optional<Location>> callback) {
        RtpTarget target = config.rtp().targetFor(serverConfig);
        World world = Bukkit.getWorld(target.world());
        if (world == null) {
            callback.accept(Optional.empty());
            return;
        }
        attempt(world, config, target, 1, callback);
    }

    private void attempt(World world, BagelRtpConfig config, RtpTarget target, int attempt, Consumer<Optional<Location>> callback) {
        if (attempt > config.rtp().maxAttempts()) {
            callback.accept(Optional.empty());
            return;
        }

        int[] coordinates = SafeLocationUtil.randomCoordinates(target);
        int x = coordinates[0];
        int z = coordinates[1];
        if (config.rtp().respectWorldBorder() && !SafeLocationUtil.withinWorldBorder(world, x, z)) {
            attempt(world, config, target, attempt + 1, callback);
            return;
        }

        world.getChunkAtAsync(x >> 4, z >> 4).whenComplete((chunk, throwable) -> {
            if (throwable != null) {
                plugin.getLogger().log(Level.WARNING, "Unable to load RTP candidate chunk", throwable);
                Bukkit.getScheduler().runTask(plugin, () -> attempt(world, config, target, attempt + 1, callback));
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                Optional<Location> location = SafeLocationUtil.findSafeLocation(world, x, z, config.rtp());
                if (location.isPresent()) {
                    callback.accept(location);
                } else {
                    attempt(world, config, target, attempt + 1, callback);
                }
            });
        });
    }
}
