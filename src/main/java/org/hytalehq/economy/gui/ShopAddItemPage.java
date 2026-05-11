package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.ShopData;
import org.hytalehq.economy.data.ShopDataManager;
import org.hytalehq.economy.util.InventoryHelper;

import java.util.List;
import java.util.UUID;

public class ShopAddItemPage {

    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private final String itemId;
    private final String itemName;
    private final int quantity;
    private final List<ShopData.ShopCategory> categories;

    public ShopAddItemPage(InventoryHelper.HeldItemResult heldItem) {
        this.itemId = heldItem.itemId;
        this.itemName = formatItemName(heldItem.itemId);
        this.quantity = heldItem.quantity;
        this.categories = ShopDataManager.getInstance().getCategories();
    }

    private String formatItemName(String itemId) {

        if (itemId == null) return "Unknown Item";
        String name = itemId;
        if (name.contains("_")) {
            String[] parts = name.split("_");
            if (parts.length >= 2) {
                name = parts[parts.length - 1];
            }
        }

        name = name.replaceAll("([a-z])([A-Z])", "$1 $2");
        return name;
    }

    private String buildHtml() {
        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .add-item-container {
                        anchor-width: 580;
                        anchor-height: 520;
                    }
                    .item-preview {
                        layout-mode: Left;
                        anchor-height: 100;
                    }
                    .item-icon-area {
                        anchor-width: 100;
                    }
                    .item-icon {
                        anchor-width: 64;
                        anchor-height: 64;
                    }
                    .item-details {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 18;
                    }
                    .item-id {
                        color: #888888;
                        font-size: 11;
                    }
                    .form-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .form-row {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .form-label {
                        anchor-width: 100;
                        color: #aaaaaa;
                        font-size: 12;
                    }
                    .form-input {
                        flex-weight: 1;
                    }
                    .form-spacer {
                        anchor-height: 8;
                    }
                    .category-select {
                        flex-weight: 1;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .cancel-btn {
                        anchor-width: 100;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .add-btn {
                        anchor-width: 120;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container add-item-container" data-hyui-title="Add Shop Item">
                        <div class="container-contents">

                            <!-- Item Preview -->
                            <div class="item-preview">
                                <div class="item-icon-area">
                                    <span class="item-icon" data-hyui-item-id=\"""");
        html.append(itemId);
        html.append("""
                \"></span>
                                </div>
                                <div class="item-details">
                                    <p class="item-name">""");
        html.append(itemName);
        html.append("""
                </p>
                                    <p class="item-id">""");
        html.append(itemId);
        html.append("""
                </p>
                                </div>
                            </div>

                            <!-- Form Section -->
                            <div class="form-section">
                                <!-- Display Name -->
                                <div class="form-row">
                                    <p class="form-label">Display Name:</p>
                                    <input id="input-name" type="text" class="form-input" value=\"""");
        html.append(itemName);
        html.append("""
                ">
                                </div>
                                <div class="form-spacer"></div>

                                <!-- Buy Price -->
                                <div class="form-row">
                                    <p class="form-label">Buy Price:</p>
                                    <input id="input-buy-price" type="number" class="form-input" value="100" placeholder="0 = cannot buy">
                                </div>
                                <div class="form-spacer"></div>

                                <!-- Sell Price -->
                                <div class="form-row">
                                    <p class="form-label">Sell Price:</p>
                                    <input id="input-sell-price" type="number" class="form-input" value="0" placeholder="0 = cannot sell">
                                </div>
                                <div class="form-spacer"></div>

                                <!-- Category -->
                                <div class="form-row">
                                    <p class="form-label">Category:</p>
                                    <select id="select-category" class="category-select">
                """);

        for (ShopData.ShopCategory category : categories) {
            html.append("<option value=\"").append(category.getId()).append("\">")
                    .append(category.getName()).append("</option>\n");
        }

        html.append("""
                                    </select>
                                </div>
                            </div>

                            <!-- Footer -->
                            <div class="footer-section">
                                <button id="btn-cancel">Cancel</button>
                                <div class="spacer"></div>
                                <button id="btn-add">Add Item</button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;

        if (categories.isEmpty()) {
            playerRef.sendMessage(Message.raw("No categories available. Create a category first."));
            new ShopAdminPage().open(playerRef, store, playerUuid, playerName, player);
            return;
        }

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-cancel", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopAdminPage().open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-add", CustomUIEventBindingType.Activating, (data, ctx) -> {

                    String displayName = ctx.getValue("input-name", String.class).orElse(itemName);
                    String buyPriceStr = ctx.getValue("input-buy-price", String.class).orElse("0");
                    String sellPriceStr = ctx.getValue("input-sell-price", String.class).orElse("0");
                    String categoryId = ctx.getValue("select-category", String.class).orElse("");

                    long buyPrice = 0;
                    long sellPrice = 0;
                    try {
                        buyPrice = Long.parseLong(buyPriceStr.trim());
                    } catch (NumberFormatException ignored) {}
                    try {
                        sellPrice = Long.parseLong(sellPriceStr.trim());
                    } catch (NumberFormatException ignored) {}

                    if (displayName.trim().isEmpty()) {
                        playerRef.sendMessage(Message.raw("Display name cannot be empty."));
                        return;
                    }
                    if (categoryId.isEmpty()) {
                        playerRef.sendMessage(Message.raw("Please select a category."));
                        return;
                    }

                    if (ShopDataManager.getInstance().findItemById(itemId) != null) {
                        playerRef.sendMessage(Message.raw("This item is already in the shop."));
                        return;
                    }

                    ShopData.ShopItem newItem = ShopDataManager.getInstance().addItem(
                            categoryId,
                            itemId,
                            displayName.trim(),
                            buyPrice,
                            sellPrice,
                            playerUuid.toString()
                    );

                    if (newItem != null) {
                        playerRef.sendMessage(Message.raw("Added " + displayName + " to the shop!"));
                        new ShopAdminPage().open(playerRef, store, playerUuid, playerName, player);
                    } else {
                        playerRef.sendMessage(Message.raw("Failed to add item. It may already exist."));
                    }
                });

        page.open(store);
    }
}
