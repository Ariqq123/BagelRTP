package dev.bagel.bagelrtp.common.config;

import java.util.Map;

public record GuiSettings(
    String mainTitle,
    String categoryTitle,
    String confirmTitle,
    int mainSize,
    int categorySize,
    String fillerMaterial,
    String backMaterial,
    String closeMaterial,
    String previousMaterial,
    String nextMaterial,
    String confirmMaterial,
    String cancelMaterial,
    String disabledMaterial,
    String defaultServerMaterial,
    boolean showOfflineServers,
    boolean hideUnavailableServers,
    boolean confirmationEnabled,
    boolean refreshStatusOnOpen
) {
    static GuiSettings parse(Map<String, Object> root) {
        return new GuiSettings(
            Configs.string(root, "main-title", "RANDOM TELEPORT"),
            Configs.string(root, "category-title", "%category% RTP"),
            Configs.string(root, "confirm-title", "Confirm RTP"),
            Configs.inventorySize(Configs.integer(root, "main-size", 27), 27),
            Configs.inventorySize(Configs.integer(root, "category-size", 27), 27),
            Configs.string(root, "filler-item", "GRAY_STAINED_GLASS_PANE"),
            Configs.string(root, "back-button-item", "ARROW"),
            Configs.string(root, "close-button-item", "BARRIER"),
            Configs.string(root, "previous-page-item", "SPECTRAL_ARROW"),
            Configs.string(root, "next-page-item", "TIPPED_ARROW"),
            Configs.string(root, "confirm-item", "LIME_WOOL"),
            Configs.string(root, "cancel-item", "RED_WOOL"),
            Configs.string(root, "disabled-item", "GRAY_DYE"),
            Configs.string(root, "default-server-item", "ENDER_PEARL"),
            Configs.bool(root, "show-offline-servers", true),
            Configs.bool(root, "hide-unavailable-servers", false),
            Configs.bool(root, "confirmation-enabled", false),
            Configs.bool(root, "refresh-status-on-open", true)
        );
    }
}
