package dev.bagel.bagelrtp.backend.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class BagelMenuHolder implements InventoryHolder {
    private final MenuType type;
    private final String categoryId;
    private final String serverId;
    private final int page;
    private Inventory inventory;

    public BagelMenuHolder(MenuType type, String categoryId, String serverId, int page) {
        this.type = type;
        this.categoryId = categoryId;
        this.serverId = serverId;
        this.page = page;
    }

    public MenuType type() {
        return type;
    }

    public String categoryId() {
        return categoryId;
    }

    public String serverId() {
        return serverId;
    }

    public int page() {
        return page;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
