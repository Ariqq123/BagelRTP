package dev.bagel.bagelrtp.common.config;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public record ServerConfig(
    String id,
    String displayName,
    String icon,
    String permission,
    boolean enabled,
    String world,
    Integer minRadius,
    Integer maxRadius
) {
    static ServerConfig parse(String id, Map<String, Object> root) {
        return new ServerConfig(
            id,
            Configs.string(root, "display-name", "&f" + id),
            Configs.string(root, "icon", Configs.string(root, "material", "ENDER_PEARL")),
            Configs.string(root, "permission", "bagelrtp.server." + id.toLowerCase()),
            Configs.bool(root, "enabled", true),
            Configs.nullableString(root, "world"),
            Configs.nullableInteger(root, "min-radius"),
            Configs.nullableInteger(root, "max-radius")
        );
    }

    public static ServerConfig defaults(String id) {
        return parse(id, Map.of());
    }

    public Optional<String> worldOverride() {
        return Optional.ofNullable(world).filter(value -> !value.isBlank());
    }

    public OptionalInt minRadiusOverride() {
        return minRadius == null ? OptionalInt.empty() : OptionalInt.of(minRadius);
    }

    public OptionalInt maxRadiusOverride() {
        return maxRadius == null ? OptionalInt.empty() : OptionalInt.of(maxRadius);
    }
}
