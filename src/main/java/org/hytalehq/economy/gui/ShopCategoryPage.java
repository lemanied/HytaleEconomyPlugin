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

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ShopCategoryPage {

    private final ShopData.ShopCategory category;
    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private long playerBalance;
    private String currencySymbol;
    private PlayerDataManager playerManager;

    public ShopCategoryPage(ShopData.ShopCategory category) {
        this.category = category;

        CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
        this.currencySymbol = currency != null ? currency.symbol : "◎";
    }

    private String buildHtml() {
        List<ShopData.ShopItem> items = category.getItems() != null ? category.getItems() : List.of();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .category-container {
                        anchor-width: 720;
                        anchor-height: 580;
                    }
                    .balance-section {
                        layout-mode: Left;
                        anchor-height: 50;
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
                    .items-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-row {
                        layout-mode: Left;
                        anchor-height: 75;
                    }
                    .item-icon-area {
                        anchor-width: 75;
                    }
                    .item-icon {
                        anchor-width: 56;
                        anchor-height: 56;
                    }
                    .item-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 14;
                    }
                    .item-prices {
                        layout-mode: Left;
                        anchor-height: 20;
                    }
                    .buy-price {
                        color: #88ff88;
                        font-size: 11;
                        anchor-width: 100;
                    }
                    .sell-price {
                        color: #ff8888;
                        font-size: 11;
                    }
                    .item-actions {
                        layout-mode: Left;
                        anchor-width: 160;
                    }
                    .buy-btn {
                        anchor-width: 75;
                        anchor-height: 35;
                    }
                    .buy-btn-disabled {
                        anchor-width: 75;
                        anchor-height: 35;
                        background-color: #444444 4;
                    }
                    .item-spacer {
                        anchor-height: 4;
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
                </style>
                <div class="page-overlay">
                    <div class="decorated-container category-container" data-hyui-title=\"""");
        html.append(category.getName());
        html.append("""
                ">
                        <div class="container-contents">

                            <!-- Balance Display -->
                            <div class="balance-section">
                                <p class="balance-label">Your Balance:</p>
                                <p class="balance-value">""");
        html.append(currencySymbol).append(formatBalance(playerBalance));
        html.append("""
                </p>
                            </div>

                            <!-- Items List -->
                            <div class="items-section">
                """);

        if (items.isEmpty()) {
            html.append("""
                                <p style="color: #888888; text-align: center;">No items in this category.</p>
                    """);
        } else {
            for (int i = 0; i < items.size(); i++) {
                ShopData.ShopItem item = items.get(i);
                html.append(buildItemRow(item, i));
                if (i < items.size() - 1) {
                    html.append("<div class=\"item-spacer\"></div>\n");
                }
            }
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

    private String buildItemRow(ShopData.ShopItem item, int index) {
        String buyPriceText = item.getBuyPrice() > 0 ? "Buy: " + currencySymbol + formatBalance(item.getBuyPrice()) : "Not for sale";
        String sellPriceText = item.getSellPrice() > 0 ? "Sell: " + currencySymbol + formatBalance(item.getSellPrice()) : "";
        String itemId = item.getItemId();

        return """
                <div class="item-row">
                    <div class="item-icon-area">
                        <span class="item-icon" data-hyui-item-id="%s"></span>
                    </div>
                    <div class="item-info">
                        <p class="item-name">%s</p>
                        <div class="item-prices">
                            <p class="buy-price">%s</p>
                            <p class="sell-price">%s</p>
                        </div>
                    </div>
                    <div class="item-actions">
                        <button id="buy-1-%d">Buy 1</button>
                        <button id="buy-64-%d">Buy 64</button>
                    </div>
                </div>
                """.formatted(
                escapeHtml(itemId),
                escapeHtml(item.getDisplayName()),
                buyPriceText,
                sellPriceText,
                index,
                index
        );
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;

        this.playerManager = EconomyPlugin.getInstance().getPlayerManager(store);
        this.playerBalance = playerManager.getBalance(playerUuid);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopMainMenu().open(playerRef, store, playerUuid, playerName, player);
                });

        List<ShopData.ShopItem> items = category.getItems() != null ? category.getItems() : List.of();
        for (int i = 0; i < items.size(); i++) {
            final ShopData.ShopItem item = items.get(i);

            page = page.addEventListener("buy-1-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                processPurchase(playerRef, store, item, 1, player);
            });

            page = page.addEventListener("buy-64-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                processPurchase(playerRef, store, item, 64, player);
            });
        }

        page.open(store);
    }

    private void processPurchase(PlayerRef playerRef, Store<EntityStore> store,
                                 ShopData.ShopItem item, int quantity, Player player) {
        if (item.getBuyPrice() <= 0) {
            playerRef.sendMessage(Message.raw("This item is not for sale."));
            return;
        }

        long totalCost = item.getBuyPrice() * quantity;

        if (!playerManager.hasBalance(playerUuid, totalCost)) {
            playerRef.sendMessage(Message.raw("Insufficient funds! Need " + currencySymbol + formatBalance(totalCost)));
            return;
        }

        if (!playerManager.removeBalance(playerUuid, totalCost)) {
            playerRef.sendMessage(Message.raw("Transaction failed."));
            return;
        }

        try {

            playerRef.sendMessage(Message.raw("Purchased " + quantity + "x " + item.getDisplayName() + " for " + currencySymbol + formatBalance(totalCost)));
            playerRef.sendMessage(Message.raw("[Item: " + item.getItemId() + " x" + quantity + " ready for pickup]"));

            this.playerBalance = playerManager.getBalance(playerUuid);
        } catch (Exception e) {

            playerManager.addBalance(playerUuid, playerName, totalCost);
            playerRef.sendMessage(Message.raw("Failed to complete purchase."));
        }
    }
}
