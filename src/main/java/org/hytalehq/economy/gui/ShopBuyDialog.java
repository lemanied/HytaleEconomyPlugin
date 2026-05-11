package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.CurrencyConfig;
import org.hytalehq.economy.data.PlayerDataManager;
import org.hytalehq.economy.data.ShopData;
import org.hytalehq.economy.util.InventoryHelper;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;

public class ShopBuyDialog {

    private final ShopData.ShopItem item;
    private final int returnCategoryIndex;
    private PageBuilder page;
    private String playerName;
    private long playerBalance;
    private String currencySymbol;
    private int playerInventoryCount;
    private PlayerDataManager playerManager;

    public ShopBuyDialog(ShopData.ShopItem item, int returnCategoryIndex) {
        this.item = item;
        this.returnCategoryIndex = returnCategoryIndex;

        CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
        this.currencySymbol = currency != null ? currency.symbol : "";
    }

    private String buildHtml() {
        boolean canBuy = item.getBuyPrice() > 0;
        boolean canSell = item.getSellPrice() > 0 && playerInventoryCount > 0;

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .buy-dialog {
                        anchor-width: 550;
                        anchor-height: 500;
                    }
                    .item-display {
                        layout-mode: Left;
                        anchor-height: 90;
                    }
                    .item-icon-area {
                        anchor-width: 90;
                    }
                    .item-icon {
                        anchor-width: 72;
                        anchor-height: 72;
                    }
                    .item-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 20;
                    }
                    .item-id {
                        color: #666666;
                        font-size: 12;
                    }
                    .prices-section {
                        layout-mode: TopScrolling;
                        anchor-height: 80;
                    }
                    .price-row {
                        layout-mode: Left;
                        anchor-height: 35;
                    }
                    .price-label {
                        anchor-width: 140;
                        color: #aaaaaa;
                        font-size: 16;
                    }
                    .price-value {
                        flex-weight: 1;
                        font-size: 16;
                    }
                    .buy-price {
                        color: #88ff88;
                    }
                    .sell-price {
                        color: #ffaa88;
                    }
                    .balance-section {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .balance-label {
                        color: #aaaaaa;
                        font-size: 14;
                        flex-weight: 1;
                    }
                    .balance-value {
                        color: #ffcc00;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .buttons-section {
                        layout-mode: TopScrolling;
                        anchor-height: 130;
                    }
                    .buy-buttons {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .sell-buttons {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .action-btn {
                        flex-weight: 1;
                        anchor-height: 45;
                    }
                    .btn-spacer {
                        anchor-width: 10;
                    }
                    .section-label {
                        anchor-width: 70;
                        color: #888888;
                        font-size: 14;
                    }
                    .inventory-count {
                        anchor-width: 120;
                        color: #aaaaff;
                        font-size: 14;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container buy-dialog" data-hyui-title="Shop">
                        <div class="container-contents">

                            <!-- Item Display -->
                            <div class="item-display">
                                <div class="item-icon-area">
                                    <span class="item-icon" data-hyui-item-id=\"""");
        html.append(escapeHtml(item.getItemId()));
        html.append("""
                \"></span>
                                </div>
                                <div class="item-info">
                                    <p class="item-name">""");
        html.append(escapeHtml(item.getDisplayName()));
        html.append("""
                </p>
                                    <p class="item-id">""");
        html.append(escapeHtml(item.getItemId()));
        html.append("""
                </p>
                                </div>
                            </div>

                            <!-- Prices -->
                            <div class="prices-section">
                                <div class="price-row">
                                    <p class="price-label">Buy Price:</p>
                                    <p class="price-value buy-price">""");
        html.append(canBuy ? currencySymbol + formatBalance(item.getBuyPrice()) : "Not for sale");
        html.append("""
                </p>
                                </div>
                                <div class="price-row">
                                    <p class="price-label">Sell Price:</p>
                                    <p class="price-value sell-price">""");
        html.append(item.getSellPrice() > 0 ? currencySymbol + formatBalance(item.getSellPrice()) : "Cannot sell");
        html.append("""
                </p>
                                </div>
                            </div>

                            <!-- Balance -->
                            <div class="balance-section">
                                <p class="balance-label">Your Balance:</p>
                                <p class="balance-value">""");
        html.append(currencySymbol).append(formatBalance(playerBalance));
        html.append("""
                </p>
                            </div>

                            <!-- Action Buttons -->
                            <div class="buttons-section">
                """);

        if (canBuy) {
            html.append("""
                                <div class="buy-buttons">
                                    <p class="section-label">Buy:</p>
                                    <button id="buy-1" class="action-btn">x1</button>
                                    <div class="btn-spacer"></div>
                                    <button id="buy-10" class="action-btn">x10</button>
                                    <div class="btn-spacer"></div>
                                    <button id="buy-64" class="action-btn">x64</button>
                                </div>
                    """);
        }

        if (item.getSellPrice() > 0) {
            html.append("""
                                <div class="sell-buttons">
                                    <p class="section-label">Sell:</p>
                                    <p class="inventory-count">You have: """);
            html.append(playerInventoryCount);
            html.append("""
                </p>
                    """);
            if (playerInventoryCount > 0) {
                html.append("""
                                    <button id="sell-1" class="action-btn">x1</button>
                                    <div class="btn-spacer"></div>
                                    <button id="sell-10" class="action-btn">x10</button>
                                    <div class="btn-spacer"></div>
                                    <button id="sell-all" class="action-btn">All</button>
                    """);
            }
            html.append("""
                                </div>
                    """);
        }

        html.append("""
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

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerName = playerName;

        this.playerManager = EconomyPlugin.getInstance().getPlayerManager(store);
        this.playerBalance = playerManager.getBalance(playerName);
        this.playerInventoryCount = InventoryHelper.countItem(player, item.getItemId());

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    ShopMainMenu menu = new ShopMainMenu();
                    menu.open(playerRef, store, playerUuid, playerName, player);
                });

        if (item.getBuyPrice() > 0) {
            page = page.addEventListener("buy-1", CustomUIEventBindingType.Activating, (data, ctx) -> {
                processPurchase(playerRef, store, 1, player);
            });
            page = page.addEventListener("buy-10", CustomUIEventBindingType.Activating, (data, ctx) -> {
                processPurchase(playerRef, store, 10, player);
            });
            page = page.addEventListener("buy-64", CustomUIEventBindingType.Activating, (data, ctx) -> {
                processPurchase(playerRef, store, 64, player);
            });
        }

        if (item.getSellPrice() > 0 && playerInventoryCount > 0) {
            page = page.addEventListener("sell-1", CustomUIEventBindingType.Activating, (data, ctx) -> {
                processSale(playerRef, store, 1, player);
            });
            page = page.addEventListener("sell-10", CustomUIEventBindingType.Activating, (data, ctx) -> {
                processSale(playerRef, store, 10, player);
            });
            page = page.addEventListener("sell-all", CustomUIEventBindingType.Activating, (data, ctx) -> {
                processSale(playerRef, store, -1, player);
            });
        }

        page.open(store);
    }

    private void processPurchase(PlayerRef playerRef, Store<EntityStore> store, int quantity, Player player) {
        long totalCost = item.getBuyPrice() * quantity;

        if (!playerManager.hasBalance(playerName, totalCost)) {
            playerRef.sendMessage(Message.raw("Insufficient funds! Need " + currencySymbol + formatBalance(totalCost)));
            return;
        }

        if (!playerManager.removeBalance(playerName, totalCost)) {
            playerRef.sendMessage(Message.raw("Transaction failed."));
            return;
        }

        boolean success = InventoryHelper.addItemToInventory(player, item.getItemId(), quantity);

        if (success) {
            playerRef.sendMessage(Message.raw("Purchased " + quantity + "x " + item.getDisplayName() + " for " + currencySymbol + formatBalance(totalCost)));

            this.playerBalance = playerManager.getBalance(playerName);
        } else {

            playerManager.addBalance(playerName, totalCost);
            playerRef.sendMessage(Message.raw("Failed to add item to inventory. Transaction refunded."));
        }
    }

    private void processSale(PlayerRef playerRef, Store<EntityStore> store, int quantity, Player player) {

        int available = InventoryHelper.countItem(player, item.getItemId());

        if (available <= 0) {
            playerRef.sendMessage(Message.raw("You don't have any " + item.getDisplayName() + " to sell."));
            return;
        }

        int sellQuantity = quantity == -1 ? available : Math.min(quantity, available);

        if (sellQuantity <= 0) {
            playerRef.sendMessage(Message.raw("You don't have any " + item.getDisplayName() + " to sell."));
            return;
        }

        boolean removed = InventoryHelper.removeItemFromInventory(player, item.getItemId(), sellQuantity);

        if (!removed) {
            playerRef.sendMessage(Message.raw("Failed to remove items from inventory."));
            return;
        }

        long totalEarned = item.getSellPrice() * sellQuantity;
        playerManager.addBalance(playerName, totalEarned);

        playerRef.sendMessage(Message.raw("Sold " + sellQuantity + "x " + item.getDisplayName() + " for " + currencySymbol + formatBalance(totalEarned)));
        this.playerBalance = playerManager.getBalance(playerName);
    }
}
