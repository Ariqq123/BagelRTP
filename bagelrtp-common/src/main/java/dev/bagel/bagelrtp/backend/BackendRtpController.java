package dev.bagel.bagelrtp.backend;

import dev.bagel.bagelrtp.backend.menu.RtpMenuManager;
import dev.bagel.bagelrtp.common.BagelRtpConstants;
import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import dev.bagel.bagelrtp.common.config.CategoryConfig;
import dev.bagel.bagelrtp.common.config.ConfigLoader;
import dev.bagel.bagelrtp.common.config.ConfigVariant;
import dev.bagel.bagelrtp.common.config.ServerConfig;
import dev.bagel.bagelrtp.common.message.PluginMessage;
import dev.bagel.bagelrtp.common.message.PluginMessageCodec;
import dev.bagel.bagelrtp.common.runtime.CooldownTracker;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class BackendRtpController implements PluginMessageListener {
    private final BackendPlatform platform;
    private final SafeTeleportFinder safeTeleportFinder;
    private final AvailabilityCache availability = new AvailabilityCache();
    private final CooldownTracker cooldowns = new CooldownTracker();
    private final Map<UUID, WarmupContext> warmups = new ConcurrentHashMap<>();
    private final RtpMenuManager menus;
    private volatile BagelRtpConfig config;

    public BackendRtpController(BackendPlatform platform, SafeTeleportFinder safeTeleportFinder) {
        this.platform = platform;
        this.safeTeleportFinder = safeTeleportFinder;
        this.menus = new RtpMenuManager(this, platform.plugin(), availability);
    }

    public void load() throws IOException {
        Path configPath = platform.plugin().getDataFolder().toPath().resolve("config.yml");
        this.config = ConfigLoader.load(configPath, ConfigVariant.BACKEND);
    }

    public void reload() throws IOException {
        load();
        availability.clear();
    }

    public BagelRtpConfig config() {
        return config;
    }

    public RtpMenuManager menus() {
        return menus;
    }

    public CooldownTracker cooldowns() {
        return cooldowns;
    }

    public void openMain(Player player) {
        if (!player.hasPermission("bagelrtp.use")) {
            BukkitText.send(player, config, "no-permission");
            return;
        }
        menus.openMain(player);
    }

    public boolean handleCommand(CommandSender sender, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("bagelrtp.reload")) {
                BukkitText.send(sender, config, "no-permission");
                return true;
            }
            try {
                reload();
                BukkitText.send(sender, config, "reload");
            } catch (IOException exception) {
                sender.sendMessage(BukkitText.color("&cBagelRTP reload failed: " + exception.getMessage()));
                platform.plugin().getLogger().log(Level.SEVERE, "Unable to reload BagelRTP config", exception);
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("info")) {
            if (!sender.hasPermission("bagelrtp.info")) {
                BukkitText.send(sender, config, "no-permission");
                return true;
            }
            sendInfo(sender);
            return true;
        }

        if (!(sender instanceof Player player)) {
            BukkitText.send(sender, config, "player-only");
            return true;
        }

        if (!player.hasPermission("bagelrtp.use")) {
            BukkitText.send(player, config, "no-permission");
            return true;
        }

        if (args.length == 0) {
            openMain(player);
            return true;
        }

        startRtp(player, args[0], "", false);
        return true;
    }

    public Set<String> tabCompletions(CommandSender sender, String[] args) {
        Set<String> completions = new HashSet<>();
        if (args.length == 1) {
            if (sender.hasPermission("bagelrtp.reload")) {
                completions.add("reload");
            }
            if (sender.hasPermission("bagelrtp.info")) {
                completions.add("info");
            }
            for (String serverId : config.servers().keySet()) {
                ServerConfig server = config.servers().get(serverId);
                if (!(sender instanceof Player player) || canUseServer(player, server)) {
                    completions.add(serverId);
                }
            }
        }
        return completions;
    }

    public void startRtp(Player player, String serverId, String categoryId, boolean arrival) {
        ServerConfig server = config.server(serverId).orElse(null);
        if (server == null) {
            BukkitText.send(player, config, "unknown-server", Map.of("server", serverId));
            return;
        }
        if (!server.enabled()) {
            BukkitText.send(player, config, "server-disabled");
            return;
        }
        if (!categoryId.isBlank()) {
            CategoryConfig category = config.category(categoryId).orElse(null);
            if (category != null && !canUseCategory(player, category)) {
                BukkitText.send(player, config, "category-denied");
                return;
            }
        }
        if (!canUseServer(player, server)) {
            BukkitText.send(player, config, "server-denied");
            return;
        }

        if (arrival) {
            executeLocalRtp(player, server, false, "");
            return;
        }

        runWithCooldownAndWarmup(player, () -> {
            if (server.id().equalsIgnoreCase(config.serverId())) {
                executeLocalRtp(player, server, true, "");
            } else {
                sendCrossServerRequest(player, server, categoryId);
            }
        });
    }

    public boolean canUseCategory(Player player, CategoryConfig category) {
        return !config.permissions().requireCategoryPermission() || player.hasPermission(category.permission());
    }

    public boolean canUseServer(Player player, ServerConfig server) {
        return !config.permissions().requireServerPermission() || player.hasPermission(server.permission());
    }

    public void requestAvailability(Player player) {
        if (config.allServerIds().isEmpty()) {
            return;
        }
        byte[] data = PluginMessageCodec.encode(PluginMessage.availabilityRequest(config.allServerIds().stream().toList()));
        player.sendPluginMessage(platform.plugin(), BagelRtpConstants.CHANNEL, data);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player carrier, byte[] payload) {
        if (!BagelRtpConstants.CHANNEL.equals(channel)) {
            return;
        }
        PluginMessageCodec.decode(payload).ifPresent(message -> {
            switch (message.type()) {
                case ARRIVAL_REQUEST -> handleArrival(message);
                case AVAILABILITY_RESPONSE -> {
                    message.availability().forEach(availability::put);
                    platform.runEntity(carrier, () -> menus.refreshIfOpen(carrier));
                }
                default -> {
                }
            }
        });
    }

    public void cancelWarmup(Player player, boolean notify) {
        WarmupContext context = warmups.remove(player.getUniqueId());
        if (context == null) {
            return;
        }
        context.task().cancel();
        if (notify) {
            BukkitText.send(player, config, "warmup-cancelled");
        }
    }

    public void handleMove(Player player, Location from, Location to) {
        if (!config.rtp().cancelWarmupOnMove() || to == null) {
            return;
        }
        if (from.getBlockX() != to.getBlockX()
            || from.getBlockY() != to.getBlockY()
            || from.getBlockZ() != to.getBlockZ()
            || !from.getWorld().equals(to.getWorld())) {
            cancelWarmup(player, true);
        }
    }

    public void handleDamage(Player player) {
        if (config.rtp().cancelWarmupOnDamage()) {
            cancelWarmup(player, true);
        }
    }

    private void runWithCooldownAndWarmup(Player player, Runnable action) {
        if (!player.hasPermission("bagelrtp.bypass.cooldown")) {
            long remaining = cooldowns.remainingSeconds(player.getUniqueId());
            if (remaining > 0L) {
                BukkitText.send(player, config, "cooldown", Map.of("seconds", Long.toString(remaining)));
                return;
            }
        }

        if (config.rtp().warmupSeconds() > 0 && !player.hasPermission("bagelrtp.bypass.warmup")) {
            cancelWarmup(player, false);
            int seconds = config.rtp().warmupSeconds();
            BukkitText.send(player, config, "warmup-start", Map.of("seconds", Integer.toString(seconds)));
            CancellableTask task = platform.runLaterEntity(player, seconds * 20L, () -> {
                warmups.remove(player.getUniqueId());
                if (!player.isOnline()) {
                    return;
                }
                action.run();
            });
            warmups.put(player.getUniqueId(), new WarmupContext(task, player.getLocation().clone()));
            return;
        }

        action.run();
    }

    private void executeLocalRtp(Player player, ServerConfig server, boolean applyCooldown, String completionToken) {
        BukkitText.send(player, config, completionToken.isBlank() ? "search-start" : "cross-server-arrival", Map.of("server", server.id()));
        safeTeleportFinder.find(player, config, server, result -> platform.runEntity(player, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (result.isEmpty()) {
                BukkitText.send(player, config, "search-failed");
                completeProxyRequest(player, completionToken, false, "No safe location found");
                return;
            }

            platform.teleport(player, result.get()).whenComplete((success, throwable) ->
                platform.runEntity(player, () -> {
                    if (throwable == null && Boolean.TRUE.equals(success)) {
                        if (applyCooldown && !player.hasPermission("bagelrtp.bypass.cooldown")) {
                            cooldowns.set(player.getUniqueId(), config.rtp().cooldownSeconds());
                        }
                        BukkitText.send(player, config, "teleport-success");
                        completeProxyRequest(player, completionToken, true, "ok");
                    } else {
                        BukkitText.send(player, config, "teleport-failed");
                        completeProxyRequest(player, completionToken, false, "Teleport failed");
                    }
                })
            );
        }));
    }

    private void sendCrossServerRequest(Player player, ServerConfig server, String categoryId) {
        if (!player.isOnline()) {
            return;
        }
        BukkitText.send(player, config, "cross-server-start", Map.of("server", server.id()));
        if (!player.hasPermission("bagelrtp.bypass.cooldown")) {
            cooldowns.set(player.getUniqueId(), config.rtp().cooldownSeconds());
        }
        byte[] payload = PluginMessageCodec.encode(PluginMessage.crossServerRequest(player.getUniqueId(), server.id(), categoryId));
        player.sendPluginMessage(platform.plugin(), BagelRtpConstants.CHANNEL, payload);
    }

    private void handleArrival(PluginMessage message) {
        Player player = Bukkit.getPlayer(message.playerId());
        if (player == null) {
            return;
        }
        platform.runEntity(player, () -> {
            ServerConfig server = config.server(message.targetServerId()).orElse(ServerConfig.defaults(message.targetServerId()));
            executeLocalRtp(player, server, false, message.token());
        });
    }

    private void completeProxyRequest(Player player, String token, boolean success, String text) {
        if (token == null || token.isBlank()) {
            return;
        }
        byte[] payload = PluginMessageCodec.encode(PluginMessage.rtpComplete(player.getUniqueId(), token, success, text));
        player.sendPluginMessage(platform.plugin(), BagelRtpConstants.CHANNEL, payload);
    }

    private void sendInfo(CommandSender sender) {
        sender.sendMessage(BukkitText.color(config.messages().get("prefix") + config.messages().get("info-header")));
        sender.sendMessage(BukkitText.color("&7Server ID: &f" + config.serverId()));
        sender.sendMessage(BukkitText.color("&7Categories: &f" + config.categories().size()));
        sender.sendMessage(BukkitText.color("&7Servers: &f" + config.servers().size()));
        if (sender instanceof Player player) {
            sender.sendMessage(BukkitText.color("&7Current server cooldown: &f" + cooldowns.remainingSeconds(player.getUniqueId()) + "s"));
        }
        sender.sendMessage(BukkitText.color("&7Debug: &f" + String.valueOf(config.debug()).toLowerCase(Locale.ROOT)));
    }
}
