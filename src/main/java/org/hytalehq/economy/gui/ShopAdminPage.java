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

public class ShopAdminPage {

    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private List<ShopData.ShopCategory> categories;

    public ShopAdminPage() {
        this.categories = ShopDataManager.getInstance().getCategories();
    }

    private String buildHtml() {
        int totalCategories = categories.size();
        int totalItems = ShopDataManager.getInstance().getTotalItemCount();
        boolean shopEnabled = ShopDataManager.getInstance().isEnabled();
        String shopStatusText = shopEnabled ? "Shop is ENABLED" : "Shop is DISABLED";
        String shopStatusColor = shopEnabled ? "#88ff88" : "#ff8888";

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .admin-container {
                        anchor-width: 650;
                        anchor-height: 540;
                    }
                    .stats-section {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .stat-box {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .stat-value {
                        font-weight: bold;
                        font-size: 28;
                        color: #ffcc00;
                        text-align: center;
                    }
                    .stat-label {
                        color: #888888;
                        font-size: 14;
                        text-align: center;
                    }
                    .status-section {
                        layout-mode: TopScrolling;
                        anchor-height: 40;
                    }
                    .status-text {
                        font-size: 16;
                        text-align: center;
                        color: """);
        html.append(shopStatusColor);
        html.append("""
                ;
                    }
                    .actions-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .action-btn {
                        anchor-height: 45;
                    }
                    .action-spacer {
                        anchor-height: 8;
                    }
                    .warning-section {
                        layout-mode: TopScrolling;
                        anchor-height: 40;
                        background-color: #3a2a2a 4;
                    }
                    .warning-text {
                        color: #ff8888;
                        font-size: 11;
                        text-align: center;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .back-btn {
                        anchor-width: 100;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .reload-btn {
                        anchor-width: 120;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container admin-container" data-hyui-title="Shop Admin">
                        <div class="container-contents">

                            <!-- Statistics -->
                            <div class="stats-section">
                                <div class="stat-box">
                                    <p class="stat-value">""");
        html.append(totalCategories);
        html.append("""
                </p>
                                    <p class="stat-label">Categories</p>
                                </div>
                                <div class="stat-box">
                                    <p class="stat-value">""");
        html.append(totalItems);
        html.append("""
                </p>
                                    <p class="stat-label">Total Items</p>
                                </div>
                            </div>

                            <!-- Shop Status -->
                            <div class="status-section">
                                <p class="status-text">""");
        html.append(shopStatusText);
        html.append("""
                </p>
                            </div>

                            <!-- Admin Actions -->
                            <div class="actions-section">
                                <button id="btn-view-categories">View/Edit Categories</button>
                                <div class="action-spacer"></div>
                                <button id="btn-add-item">Add New Item (from hand)</button>
                                <div class="action-spacer"></div>
                                <button id="btn-toggle-shop">Toggle Shop On/Off</button>
                                <div class="action-spacer"></div>
                                <button id="btn-view-analytics">View Sales Analytics</button>
                            </div>

                            <!-- Warning -->
                            <div class="warning-section">
                                <p class="warning-text">Changes are saved to shop.json automatically.</p>
                            </div>

                            <!-- Footer -->
                            <div class="footer-section">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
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

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopMainMenu().open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-view-categories", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopCategoriesPage().open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-add-item", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    InventoryHelper.HeldItemResult heldItem = InventoryHelper.getHeldItem(player);
                    if (heldItem == null) {
                        playerRef.sendMessage(Message.raw("Hold an item in your hand to add it to the shop."));
                        return;
                    }

                    if (ShopDataManager.getInstance().findItemById(heldItem.itemId) != null) {
                        playerRef.sendMessage(Message.raw("This item is already in the shop: " + heldItem.itemId));
                        return;
                    }

                    new ShopAddItemPage(heldItem).open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-toggle-shop", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    boolean currentState = ShopDataManager.getInstance().isEnabled();
                    ShopDataManager.getInstance().setEnabled(!currentState);

                    if (!currentState) {
                        playerRef.sendMessage(Message.raw("Shop is now ENABLED"));
                    } else {
                        playerRef.sendMessage(Message.raw("Shop is now DISABLED"));
                    }

                    this.categories = ShopDataManager.getInstance().getCategories();
                    open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-view-analytics", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    playerRef.sendMessage(Message.raw("Analytics feature coming soon."));
                });

        page.open(store);
    }
}
