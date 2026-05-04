package dev.bagel.bagelrtp.common.config;

import java.util.Map;

public record WorldRtpSettings(String world, int minRadius, int maxRadius) {
    static WorldRtpSettings parse(String world, Map<String, Object> root, int defaultMin, int defaultMax) {
        return new WorldRtpSettings(
            world,
            Math.max(0, Configs.integer(root, "min-radius", defaultMin)),
            Math.max(1, Configs.integer(root, "max-radius", defaultMax))
        );
    }
}
