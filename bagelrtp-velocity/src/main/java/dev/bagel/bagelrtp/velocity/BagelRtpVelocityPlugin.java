package dev.bagel.bagelrtp.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerPing;
import dev.bagel.bagelrtp.common.BagelRtpConstants;
import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import dev.bagel.bagelrtp.common.config.ConfigLoader;
import dev.bagel.bagelrtp.common.config.ConfigVariant;
import dev.bagel.bagelrtp.common.message.PluginMessage;
import dev.bagel.bagelrtp.common.message.PluginMessageCodec;
import dev.bagel.bagelrtp.common.message.ServerAvailability;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

@Plugin(
    id = "bagelrtp",
    name = "BagelRTP-Velocity",
    version = "1.0.0",
    description = "Velocity proxy coordinator for BagelRTP.",
    authors = {"Bagel"}
)
public final class BagelRtpVelocityPlugin {
    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;
    private final MinecraftChannelIdentifier channel = MinecraftChannelIdentifier.from(BagelRtpConstants.CHANNEL);
    private final ConcurrentMap<UUID, PendingRtpRequest> pendingByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, PendingRtpRequest> pendingByToken = new ConcurrentHashMap<>();
    private volatile BagelRtpConfig config;

    @Inject
    public BagelRtpVelocityPlugin(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        try {
            config = ConfigLoader.load(dataDirectory.resolve("config.yml"), ConfigVariant.VELOCITY);
        } catch (IOException exception) {
            logger.error("Unable to load BagelRTP Velocity config", exception);
            return;
        }

        proxy.getChannelRegistrar().register(channel);
        proxy.getScheduler()
            .buildTask(this, this::cleanupExpiredRequests)
            .delay(30, TimeUnit.SECONDS)
            .repeat(30, TimeUnit.SECONDS)
            .schedule();
        logger.info("BagelRTP Velocity coordinator enabled");
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getIdentifier().equals(channel)) {
            return;
        }
        event.setResult(PluginMessageEvent.ForwardResult.handled());
        if (!(event.getSource() instanceof ServerConnection connection)) {
            return;
        }

        PluginMessageCodec.decode(event.getData()).ifPresent(message -> {
            switch (message.type()) {
                case CROSS_SERVER_REQUEST -> handleCrossServerRequest(connection.getPlayer(), message);
                case AVAILABILITY_REQUEST -> handleAvailabilityRequest(connection, message);
                case RTP_COMPLETE -> handleCompletion(message);
                default -> {
                }
            }
        });
    }

    @Subscribe
    public void onServerConnected(ServerConnectedEvent event) {
        PendingRtpRequest pending = pendingByPlayer.get(event.getPlayer().getUniqueId());
        if (pending == null) {
            return;
        }
        String connectedServer = event.getServer().getServerInfo().getName();
        if (!connectedServer.equalsIgnoreCase(pending.targetServerId())) {
            return;
        }

        proxy.getScheduler()
            .buildTask(this, () -> sendArrivalRequest(event.getServer(), pending))
            .delay(500, TimeUnit.MILLISECONDS)
            .schedule();
    }

    private void handleCrossServerRequest(Player player, PluginMessage message) {
        if (!player.getUniqueId().equals(message.playerId())) {
            logger.warn("Rejected BagelRTP request with mismatched carrier player {}", player.getUsername());
            return;
        }

        Optional<RegisteredServer> target = proxy.getServer(message.targetServerId());
        if (target.isEmpty()) {
            player.sendMessage(VelocityText.message(config, "unknown-server", Map.of("server", message.targetServerId())));
            return;
        }

        String permission = "bagelrtp.server." + message.targetServerId().toLowerCase();
        if (config.permissions().requireServerPermission() && !player.hasPermission(permission)) {
            player.sendMessage(VelocityText.message(config, "server-denied"));
            return;
        }

        String token = UUID.randomUUID().toString();
        PendingRtpRequest pending = new PendingRtpRequest(
            player.getUniqueId(),
            message.targetServerId(),
            message.categoryId(),
            token,
            Instant.now()
        );
        PendingRtpRequest previous = pendingByPlayer.put(player.getUniqueId(), pending);
        if (previous != null) {
            pendingByToken.remove(previous.token());
        }
        pendingByToken.put(token, pending);

        player.sendMessage(VelocityText.message(config, "cross-server-start", Map.of("server", message.targetServerId())));
        player.createConnectionRequest(target.get()).connect().thenAccept(result -> {
            if (!result.isSuccessful()) {
                removePending(pending);
                player.sendMessage(VelocityText.message(config, "proxy-unavailable"));
            }
        });
    }

    private void handleAvailabilityRequest(ServerConnection connection, PluginMessage message) {
        List<CompletableFuture<ServerAvailability>> futures = new ArrayList<>();
        for (String serverId : message.requestedServers()) {
            Optional<RegisteredServer> server = proxy.getServer(serverId);
            if (server.isEmpty()) {
                futures.add(CompletableFuture.completedFuture(ServerAvailability.unknown(serverId)));
                continue;
            }
            futures.add(server.get().ping().handle((ping, throwable) -> {
                if (throwable != null) {
                    return new ServerAvailability(serverId, true, false, -1);
                }
                int players = ping.getPlayers().map(ServerPing.Players::getOnline).orElse(-1);
                return new ServerAvailability(serverId, true, true, players);
            }));
        }

        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).thenRun(() -> {
            List<ServerAvailability> availability = futures.stream().map(CompletableFuture::join).toList();
            connection.sendPluginMessage(channel, PluginMessageCodec.encode(PluginMessage.availabilityResponse(availability)));
        });
    }

    private void handleCompletion(PluginMessage message) {
        PendingRtpRequest pending = pendingByToken.get(message.token());
        if (pending == null) {
            return;
        }
        removePending(pending);
        if (config.debug()) {
            logger.info("BagelRTP request {} completed for {} success={}", message.token(), message.playerId(), message.success());
        }
    }

    private void sendArrivalRequest(RegisteredServer server, PendingRtpRequest pending) {
        if (!pendingByToken.containsKey(pending.token())) {
            return;
        }
        byte[] payload = PluginMessageCodec.encode(PluginMessage.arrivalRequest(
            pending.playerId(),
            pending.targetServerId(),
            pending.categoryId(),
            pending.token()
        ));
        boolean sent = server.sendPluginMessage(channel, payload);
        if (!sent && config.debug()) {
            logger.warn("BagelRTP arrival message for {} could not be sent to {}", pending.playerId(), pending.targetServerId());
        }
    }

    private void cleanupExpiredRequests() {
        Instant cutoff = Instant.now().minus(config.pendingTimeout());
        for (PendingRtpRequest pending : List.copyOf(pendingByToken.values())) {
            if (pending.createdAt().isBefore(cutoff)) {
                removePending(pending);
                proxy.getPlayer(pending.playerId()).ifPresent(player ->
                    player.sendMessage(VelocityText.message(config, "teleport-failed"))
                );
            }
        }
    }

    private void removePending(PendingRtpRequest pending) {
        pendingByToken.remove(pending.token(), pending);
        pendingByPlayer.remove(pending.playerId(), pending);
    }
}
