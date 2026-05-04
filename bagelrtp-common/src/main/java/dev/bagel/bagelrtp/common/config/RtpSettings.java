package dev.bagel.bagelrtp.common.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public record RtpSettings(
    int cooldownSeconds,
    int warmupSeconds,
    boolean cancelWarmupOnMove,
    boolean cancelWarmupOnDamage,
    String defaultWorld,
    int minRadius,
    int maxRadius,
    int maxAttempts,
    boolean respectWorldBorder,
    boolean allowWater,
    Set<String> unsafeMaterials,
    Set<String> biomeBlacklist,
    Map<String, WorldRtpSettings> worlds
) {
    static RtpSettings parse(Map<String, Object> root) {
        int minRadius = Math.max(0, Configs.integer(root, "min-radius", 500));
        int maxRadius = Math.max(minRadius + 1, Configs.integer(root, "max-radius", 5000));
        Map<String, WorldRtpSettings> worlds = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : Configs.map(root, "worlds").entrySet()) {
            worlds.put(entry.getKey(), WorldRtpSettings.parse(entry.getKey(), Configs.asMap(entry.getValue()), minRadius, maxRadius));
        }

        return new RtpSettings(
            Math.max(0, Configs.integer(root, "cooldown-seconds", 300)),
            Math.max(0, Configs.integer(root, "warmup-seconds", 5)),
            Configs.bool(root, "cancel-warmup-on-move", true),
            Configs.bool(root, "cancel-warmup-on-damage", true),
            Configs.string(root, "default-world", "world"),
            minRadius,
            maxRadius,
            Math.max(1, Configs.integer(root, "max-attempts", 64)),
            Configs.bool(root, "respect-world-border", true),
            Configs.bool(root, "allow-water", false),
            normalize(Configs.stringList(root, "unsafe-materials", List.of(
                "LAVA",
                "FIRE",
                "SOUL_FIRE",
                "CACTUS",
                "MAGMA_BLOCK",
                "CAMPFIRE",
                "SOUL_CAMPFIRE",
                "SWEET_BERRY_BUSH",
                "POWDER_SNOW"
            ))),
            normalize(Configs.stringList(root, "biome-blacklist", List.of())),
            Map.copyOf(worlds)
        );
    }

    public RtpTarget targetFor(ServerConfig serverConfig) {
        String world = serverConfig.worldOverride().orElse(defaultWorld);
        WorldRtpSettings worldSettings = worlds.get(world);
        int resolvedMin = serverConfig.minRadiusOverride()
            .orElse(worldSettings == null ? minRadius : worldSettings.minRadius());
        int resolvedMax = serverConfig.maxRadiusOverride()
            .orElse(worldSettings == null ? maxRadius : worldSettings.maxRadius());
        if (resolvedMax <= resolvedMin) {
            resolvedMax = resolvedMin + 1;
        }
        return new RtpTarget(world, resolvedMin, resolvedMax);
    }

    private static Set<String> normalize(List<String> values) {
        return values.stream()
            .map(value -> value.trim().toUpperCase())
            .filter(value -> !value.isBlank())
            .collect(Collectors.toUnmodifiableSet());
    }
}
