package dev.bagel.bagelrtp.folia;

import dev.bagel.bagelrtp.backend.BackendPlatform;
import dev.bagel.bagelrtp.backend.SafeLocationUtil;
import dev.bagel.bagelrtp.backend.SafeTeleportFinder;
import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import dev.bagel.bagelrtp.common.config.RtpTarget;
import dev.bagel.bagelrtp.common.config.ServerConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.function.Consumer;

public final class FoliaSafeTeleportFinder implements SafeTeleportFinder {
    private final BackendPlatform platform;

    public FoliaSafeTeleportFinder(BackendPlatform platform) {
        this.platform = platform;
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

        platform.runAt(new Location(world, x, 0, z), () -> {
            Optional<Location> location = SafeLocationUtil.findSafeLocation(world, x, z, config.rtp());
            if (location.isPresent()) {
                callback.accept(location);
            } else {
                platform.runAsync(() -> attempt(world, config, target, attempt + 1, callback));
            }
        });
    }
}
