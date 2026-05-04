package dev.bagel.bagelrtp.backend;

import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import dev.bagel.bagelrtp.common.config.ServerConfig;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.function.Consumer;

public interface SafeTeleportFinder {
    void find(Player player, BagelRtpConfig config, ServerConfig serverConfig, Consumer<Optional<Location>> callback);
}
