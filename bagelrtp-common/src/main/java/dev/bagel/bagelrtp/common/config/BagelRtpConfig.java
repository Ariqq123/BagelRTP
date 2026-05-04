package dev.bagel.bagelrtp.common.config;

import java.time.Duration;
import java.util.Collections;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record BagelRtpConfig(
    String serverId,
    boolean debug,
    Duration pendingTimeout,
    GuiSettings gui,
    PermissionSettings permissions,
    RtpSettings rtp,
    MessageSettings messages,
    Map<String, CategoryConfig> categories,
    Map<String, ServerConfig> servers
) {
    static BagelRtpConfig parse(Map<String, Object> root) {
        Map<String, CategoryConfig> categories = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : Configs.map(root, "categories").entrySet()) {
            CategoryConfig category = CategoryConfig.parse(entry.getKey(), Configs.asMap(entry.getValue()));
            categories.put(entry.getKey(), category);
        }

        Map<String, ServerConfig> servers = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : Configs.map(root, "servers").entrySet()) {
            servers.put(entry.getKey(), ServerConfig.parse(entry.getKey(), Configs.asMap(entry.getValue())));
        }
        for (CategoryConfig category : categories.values()) {
            for (String serverId : category.servers()) {
                servers.putIfAbsent(serverId, ServerConfig.defaults(serverId));
            }
        }

        return new BagelRtpConfig(
            Configs.string(root, "server-id", "overworld"),
            Configs.bool(root, "debug", false),
            Duration.ofSeconds(Math.max(5, Configs.integer(root, "pending-timeout-seconds", 60))),
            GuiSettings.parse(Configs.map(root, "gui")),
            PermissionSettings.parse(Configs.map(root, "permissions")),
            RtpSettings.parse(Configs.map(root, "rtp")),
            MessageSettings.parse(Configs.map(root, "messages")),
            Collections.unmodifiableMap(new LinkedHashMap<>(categories)),
            Collections.unmodifiableMap(new LinkedHashMap<>(servers))
        );
    }

    public Optional<CategoryConfig> category(String id) {
        return Optional.ofNullable(categories.get(id));
    }

    public Optional<ServerConfig> server(String id) {
        return Optional.ofNullable(servers.get(id));
    }

    public Collection<String> allServerIds() {
        return servers.keySet();
    }
}
