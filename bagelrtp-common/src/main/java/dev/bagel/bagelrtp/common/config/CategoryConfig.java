package dev.bagel.bagelrtp.common.config;

import java.util.List;
import java.util.Map;

public record CategoryConfig(
    String id,
    String displayName,
    String icon,
    List<String> description,
    List<String> servers,
    String permission,
    boolean enabled
) {
    static CategoryConfig parse(String id, Map<String, Object> root) {
        return new CategoryConfig(
            id,
            Configs.string(root, "display-name", "&f" + id),
            Configs.string(root, "icon", switch (id.toLowerCase()) {
                case "overworld" -> "GRASS_BLOCK";
                case "nether" -> "NETHERRACK";
                case "end" -> "END_STONE";
                default -> "COMPASS";
            }),
            Configs.stringList(root, "description", List.of("&7Teleport to a random location.")),
            Configs.stringList(root, "servers", List.of()),
            Configs.string(root, "permission", "bagelrtp.category." + id.toLowerCase()),
            Configs.bool(root, "enabled", true)
        );
    }
}
