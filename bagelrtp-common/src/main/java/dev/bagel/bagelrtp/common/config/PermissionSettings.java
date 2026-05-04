package dev.bagel.bagelrtp.common.config;

import java.util.Map;

public record PermissionSettings(
    boolean requireCategoryPermission,
    boolean requireServerPermission,
    boolean hideNoPermissionCategories,
    boolean hideNoPermissionServers
) {
    static PermissionSettings parse(Map<String, Object> root) {
        return new PermissionSettings(
            Configs.bool(root, "require-category-permission", true),
            Configs.bool(root, "require-server-permission", true),
            Configs.bool(root, "hide-no-permission-categories", false),
            Configs.bool(root, "hide-no-permission-servers", false)
        );
    }
}
