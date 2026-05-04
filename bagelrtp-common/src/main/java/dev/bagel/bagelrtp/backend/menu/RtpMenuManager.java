package dev.bagel.bagelrtp.backend.menu;

import dev.bagel.bagelrtp.backend.AvailabilityCache;
import dev.bagel.bagelrtp.backend.BackendRtpController;
import dev.bagel.bagelrtp.backend.BukkitText;
import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import dev.bagel.bagelrtp.common.config.CategoryConfig;
import dev.bagel.bagelrtp.common.config.ServerConfig;
import dev.bagel.bagelrtp.common.message.ServerAvailability;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RtpMenuManager {
    private final BackendRtpController controller;
    private final JavaPlugin plugin;
    private final AvailabilityCache availability;
    private final NamespacedKey actionKey;
    private final NamespacedKey categoryKey;
    private final NamespacedKey serverKey;
    private final NamespacedKey pageKey;

    public RtpMenuManager(BackendRtpController controller, JavaPlugin plugin, AvailabilityCache availability) {
        this.controller = controller;
        this.plugin = plugin;
        this.availability = availability;
        this.actionKey = new NamespacedKey(plugin, "action");
        this.categoryKey = new NamespacedKey(plugin, "category");
        this.serverKey = new NamespacedKey(plugin, "server");
        this.pageKey = new NamespacedKey(plugin, "page");
    }

    public void openMain(Player player) {
        openMain(player, true);
    }

    private void openMain(Player player, boolean requestStatus) {
        BagelRtpConfig config = controller.config();
        if (requestStatus && config.gui().refreshStatusOnOpen()) {
            controller.requestAvailability(player);
        }

        BagelMenuHolder holder = new BagelMenuHolder(MenuType.MAIN, "", "", 0);
        Inventory inventory = Bukkit.createInventory(holder, config.gui().mainSize(), BukkitText.color(config.gui().mainTitle()));
        holder.inventory(inventory);
        fill(inventory, material(config.gui().fillerMaterial(), Material.GRAY_STAINED_GLASS_PANE));

        List<CategoryConfig> categories = config.categories().values().stream()
            .filter(CategoryConfig::enabled)
            .filter(category -> canDisplayCategory(player, config, category))
            .toList();
        List<Integer> slots = centeredSlots(inventory.getSize(), categories.size());
        for (int index = 0; index < categories.size() && index < slots.size(); index++) {
            CategoryConfig category = categories.get(index);
            boolean permitted = controller.canUseCategory(player, category);
            inventory.setItem(slots.get(index), categoryItem(player, config, category, permitted));
        }

        player.openInventory(inventory);
    }

    public void openCategory(Player player, String categoryId, int page) {
        openCategory(player, categoryId, page, true);
    }

    private void openCategory(Player player, String categoryId, int page, boolean requestStatus) {
        BagelRtpConfig config = controller.config();
        CategoryConfig category = config.category(categoryId).orElse(null);
        if (category == null) {
            openMain(player, requestStatus);
            return;
        }
        if (requestStatus && config.gui().refreshStatusOnOpen()) {
            controller.requestAvailability(player);
        }

        String title = config.gui().categoryTitle().replace("%category%", BukkitText.color(category.displayName()));
        BagelMenuHolder holder = new BagelMenuHolder(MenuType.CATEGORY, categoryId, "", page);
        Inventory inventory = Bukkit.createInventory(holder, config.gui().categorySize(), BukkitText.color(title));
        holder.inventory(inventory);
        fill(inventory, material(config.gui().fillerMaterial(), Material.GRAY_STAINED_GLASS_PANE));

        List<Integer> contentSlots = contentSlots(inventory.getSize());
        List<ServerConfig> servers = visibleServers(player, config, category);
        int maxPage = Math.max(0, (servers.size() - 1) / Math.max(1, contentSlots.size()));
        int safePage = Math.max(0, Math.min(page, maxPage));
        int start = safePage * contentSlots.size();
        for (int index = 0; index < contentSlots.size() && start + index < servers.size(); index++) {
            ServerConfig server = servers.get(start + index);
            inventory.setItem(contentSlots.get(index), serverItem(player, config, server));
        }

        int bottom = inventory.getSize() - 9;
        inventory.setItem(bottom, controlItem(config.gui().backMaterial(), Material.ARROW, "&eBack", List.of("&7Return to categories."), MenuAction.BACK, "", "", 0));
        inventory.setItem(bottom + 4, controlItem(config.gui().closeMaterial(), Material.BARRIER, "&cClose", List.of(), MenuAction.CLOSE, "", "", 0));
        if (safePage > 0) {
            inventory.setItem(bottom + 3, controlItem(config.gui().previousMaterial(), Material.SPECTRAL_ARROW, "&ePrevious", List.of(), MenuAction.PREVIOUS_PAGE, categoryId, "", safePage - 1));
        }
        if (safePage < maxPage) {
            inventory.setItem(bottom + 5, controlItem(config.gui().nextMaterial(), Material.TIPPED_ARROW, "&eNext", List.of(), MenuAction.NEXT_PAGE, categoryId, "", safePage + 1));
        }

        player.openInventory(inventory);
    }

    public void openConfirm(Player player, String categoryId, String serverId) {
        BagelRtpConfig config = controller.config();
        ServerConfig server = config.server(serverId).orElse(null);
        if (server == null) {
            openCategory(player, categoryId, 0);
            return;
        }

        BagelMenuHolder holder = new BagelMenuHolder(MenuType.CONFIRM, categoryId, serverId, 0);
        Inventory inventory = Bukkit.createInventory(holder, 27, BukkitText.color(config.gui().confirmTitle()));
        holder.inventory(inventory);
        fill(inventory, material(config.gui().fillerMaterial(), Material.GRAY_STAINED_GLASS_PANE));

        inventory.setItem(11, controlItem(config.gui().confirmMaterial(), Material.LIME_WOOL, "&aConfirm", List.of("&7RTP to " + server.displayName()), MenuAction.CONFIRM, categoryId, serverId, 0));
        inventory.setItem(13, serverItem(player, config, server));
        inventory.setItem(15, controlItem(config.gui().cancelMaterial(), Material.RED_WOOL, "&cCancel", List.of(), MenuAction.CANCEL, categoryId, serverId, 0));
        inventory.setItem(18, controlItem(config.gui().backMaterial(), Material.ARROW, "&eBack", List.of(), MenuAction.BACK, categoryId, "", 0));
        inventory.setItem(22, controlItem(config.gui().closeMaterial(), Material.BARRIER, "&cClose", List.of(), MenuAction.CLOSE, "", "", 0));
        player.openInventory(inventory);
    }

    public void refreshIfOpen(Player player) {
        if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof BagelMenuHolder holder)) {
            return;
        }
        switch (holder.type()) {
            case MAIN -> openMain(player, false);
            case CATEGORY -> openCategory(player, holder.categoryId(), holder.page(), false);
            case CONFIRM -> openConfirm(player, holder.categoryId(), holder.serverId());
        }
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getView().getTopInventory().getHolder() instanceof BagelMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return;
        }

        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        MenuAction action = action(data);
        String categoryId = data.getOrDefault(categoryKey, PersistentDataType.STRING, holder.categoryId());
        String serverId = data.getOrDefault(serverKey, PersistentDataType.STRING, holder.serverId());
        int page = data.getOrDefault(pageKey, PersistentDataType.INTEGER, holder.page());

        switch (action) {
            case CATEGORY -> openCategory(player, categoryId, 0);
            case SERVER -> {
                if (controller.config().gui().confirmationEnabled()) {
                    openConfirm(player, categoryId, serverId);
                } else {
                    player.closeInventory();
                    controller.startRtp(player, serverId, categoryId, false);
                }
            }
            case CONFIRM -> {
                player.closeInventory();
                controller.startRtp(player, serverId, categoryId, false);
            }
            case BACK -> {
                if (holder.type() == MenuType.MAIN) {
                    return;
                }
                if (holder.type() == MenuType.CONFIRM && !categoryId.isBlank()) {
                    openCategory(player, categoryId, 0);
                } else {
                    openMain(player);
                }
            }
            case CLOSE, CANCEL -> player.closeInventory();
            case PREVIOUS_PAGE, NEXT_PAGE -> openCategory(player, categoryId, page);
            case NONE -> {
            }
        }
    }

    private ItemStack categoryItem(Player player, BagelRtpConfig config, CategoryConfig category, boolean permitted) {
        List<String> lore = new ArrayList<>(category.description());
        long available = category.servers().stream()
            .map(serverId -> config.server(serverId).orElse(ServerConfig.defaults(serverId)))
            .filter(ServerConfig::enabled)
            .filter(server -> controller.canUseServer(player, server))
            .filter(server -> {
                ServerAvailability status = availability.get(server.id());
                return !status.known() || status.online();
            })
            .count();
        lore.add("");
        lore.add("&7Available servers: &f" + available + "&7/&f" + category.servers().size());
        lore.add(permitted ? "&aYou can use this category." : "&cNo category permission.");
        return controlItem(
            category.icon(),
            Material.COMPASS,
            category.displayName(),
            lore,
            permitted ? MenuAction.CATEGORY : MenuAction.NONE,
            category.id(),
            "",
            0
        );
    }

    private ItemStack serverItem(Player player, BagelRtpConfig config, ServerConfig server) {
        ServerAvailability status = availability.get(server.id());
        boolean permitted = controller.canUseServer(player, server);
        boolean online = !status.known() || status.online();
        boolean disabled = !server.enabled() || !permitted || !online;
        List<String> lore = new ArrayList<>();
        lore.add("&7Server ID: &f" + server.id());
        if (status.known()) {
            lore.add(status.online() ? "&7Status: &aOnline" : "&7Status: &cOffline");
            if (status.playerCount() >= 0) {
                lore.add("&7Players: &f" + status.playerCount());
            }
        } else {
            lore.add("&7Status: &eUnknown");
        }
        lore.add(permitted ? "&aYou can use this server." : "&cNo server permission.");
        if (!server.enabled()) {
            lore.add("&cThis destination is disabled.");
        }
        if (!online) {
            lore.add("&cThis server is unavailable.");
        }

        String name = disabled ? "&7" + stripColor(server.displayName()) : server.displayName();
        String materialName = disabled ? config.gui().disabledMaterial() : server.icon();
        return controlItem(
            materialName,
            disabled ? Material.GRAY_DYE : material(config.gui().defaultServerMaterial(), Material.ENDER_PEARL),
            name,
            lore,
            disabled ? MenuAction.NONE : MenuAction.SERVER,
            "",
            server.id(),
            0
        );
    }

    private ItemStack controlItem(String materialName, Material fallback, String displayName, List<String> lore, MenuAction action, String categoryId, String serverId, int page) {
        ItemStack item = new ItemStack(material(materialName, fallback));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(BukkitText.color(displayName));
            meta.setLore(lore.stream().map(BukkitText::color).toList());
            meta.addItemFlags(ItemFlag.values());
            PersistentDataContainer data = meta.getPersistentDataContainer();
            data.set(actionKey, PersistentDataType.STRING, action.name());
            data.set(categoryKey, PersistentDataType.STRING, categoryId == null ? "" : categoryId);
            data.set(serverKey, PersistentDataType.STRING, serverId == null ? "" : serverId);
            data.set(pageKey, PersistentDataType.INTEGER, page);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void fill(Inventory inventory, Material material) {
        ItemStack filler = controlItem(material.name(), Material.GRAY_STAINED_GLASS_PANE, " ", List.of(), MenuAction.NONE, "", "", 0);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private boolean canDisplayCategory(Player player, BagelRtpConfig config, CategoryConfig category) {
        return controller.canUseCategory(player, category) || !config.permissions().hideNoPermissionCategories();
    }

    private List<ServerConfig> visibleServers(Player player, BagelRtpConfig config, CategoryConfig category) {
        List<ServerConfig> servers = new ArrayList<>();
        for (String serverId : category.servers()) {
            ServerConfig server = config.server(serverId).orElse(ServerConfig.defaults(serverId));
            ServerAvailability status = availability.get(server.id());
            if (!server.enabled() && config.gui().hideUnavailableServers()) {
                continue;
            }
            if (status.known() && !status.online() && !config.gui().showOfflineServers()) {
                continue;
            }
            if (!controller.canUseServer(player, server) && config.permissions().hideNoPermissionServers()) {
                continue;
            }
            servers.add(server);
        }
        return servers;
    }

    private Material material(String materialName, Material fallback) {
        if (materialName == null || materialName.isBlank()) {
            return fallback;
        }
        Material material = Material.matchMaterial(materialName.toUpperCase(Locale.ROOT));
        return material == null || material.isAir() ? fallback : material;
    }

    private MenuAction action(PersistentDataContainer data) {
        String raw = data.get(actionKey, PersistentDataType.STRING);
        if (raw == null) {
            return MenuAction.NONE;
        }
        try {
            return MenuAction.valueOf(raw);
        } catch (IllegalArgumentException exception) {
            return MenuAction.NONE;
        }
    }

    private List<Integer> centeredSlots(int inventorySize, int itemCount) {
        if (inventorySize == 27 && itemCount <= 3) {
            return List.of(11, 13, 15);
        }
        List<Integer> content = contentSlots(inventorySize);
        if (itemCount >= content.size()) {
            return content;
        }
        int start = Math.max(0, (content.size() - itemCount) / 2);
        return content.subList(start, content.size());
    }

    private List<Integer> contentSlots(int inventorySize) {
        int rows = inventorySize / 9;
        List<Integer> slots = new ArrayList<>();
        for (int row = 1; row < rows - 1; row++) {
            for (int column = 1; column < 8; column++) {
                slots.add(row * 9 + column);
            }
        }
        if (slots.isEmpty()) {
            for (int slot = 0; slot < Math.max(0, inventorySize - 9); slot++) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private String stripColor(String input) {
        return input.replaceAll("(?i)&[0-9A-FK-OR]", "");
    }
}
