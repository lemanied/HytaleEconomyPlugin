package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.PlayerData;
import org.hytalehq.economy.data.PlayerDataManager;
import org.hytalehq.economy.util.InventoryHelper;

import java.util.ArrayList;
import java.util.List;

public class BoughtItemsPage {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    public static class DisplayItem {
        public final String itemId;
        public final String itemName;
        public final int quantity;
        public final long pricePaid;
        public final String sellerName;
        public final String purchaseType;
        public final String purchaseDate;
        public final boolean isExpiringSoon;

        public DisplayItem(PlayerData.PendingItem item) {
            this.itemId = item.itemId;
            this.itemName = item.itemName;
            this.quantity = item.quantity;
            this.pricePaid = item.pricePaid;
            this.sellerName = item.sellerName;
            this.purchaseType = formatPurchaseType(item.purchaseType);
            this.purchaseDate = formatTimestamp(item.purchaseTime);
            this.isExpiringSoon = isExpiringSoon(item.expiresAt);
        }

        private static String formatPurchaseType(String type) {
            if (type == null) return "Purchase";
            return switch (type) {
                case "BUY_NOW" -> "Buy Now";
                case "AUCTION_WON" -> "Won Auction";
                case "CANCELLED" -> "Cancelled";
                case "EXPIRED" -> "Expired";
                default -> type;
            };
        }

        private static String formatTimestamp(long timestamp) {
            long diff = System.currentTimeMillis() - timestamp;
            long minutes = diff / (60 * 1000);
            long hours = diff / (60 * 60 * 1000);
            long days = diff / (24 * 60 * 60 * 1000);

            if (days > 0) return days + " day" + (days > 1 ? "s" : "") + " ago";
            if (hours > 0) return hours + " hour" + (hours > 1 ? "s" : "") + " ago";
            if (minutes > 0) return minutes + " min" + (minutes > 1 ? "s" : "") + " ago";
            return "Just now";
        }

        private static boolean isExpiringSoon(long expiresAt) {
            long remaining = expiresAt - System.currentTimeMillis();
            return remaining < (24 * 60 * 60 * 1000);
        }
    }

    private PageBuilder page;
    private String username;
    private String playerName;
    private Player player;
    private Store<EntityStore> store;
    private List<DisplayItem> displayItems = new ArrayList<>();
    private PlayerDataManager playerManager;

    public BoughtItemsPage() {

    }

    private void loadPendingItems(String username) {
        this.username = username;
        displayItems.clear();

        List<PlayerData.PendingItem> items = playerManager.getPendingItems(username);
        for (PlayerData.PendingItem item : items) {
            displayItems.add(new DisplayItem(item));
        }
    }

    private String buildHtml() {
        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .bought-container {
                        anchor-width: 700;
                        anchor-height: 550;
                    }
                    .header-section {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .header-title {
                        font-weight: bold;
                        font-size: 18;
                        flex-weight: 1;
                    }
                    .header-count {
                        color: #ffcc00;
                        font-size: 16;
                    }
                    .items-area {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-row {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .item-row-expiring {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .item-icon-area {
                        anchor-width: 75;
                    }
                    .item-icon {
                        anchor-width: 56;
                        anchor-height: 56;
                    }
                    .item-details {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 16;
                    }
                    .item-info {
                        color: #888888;
                        font-size: 13;
                    }
                    .item-price {
                        color: #ffcc00;
                        font-size: 14;
                    }
                    .item-type {
                        font-size: 13;
                    }
                    .type-buy {
                        color: #88ff88;
                    }
                    .type-won {
                        color: #88ccff;
                    }
                    .item-date {
                        layout-mode: TopScrolling;
                        anchor-width: 120;
                    }
                    .date-text {
                        color: #888888;
                        font-size: 13;
                    }
                    .expiring-text {
                        color: #ff8888;
                        font-size: 12;
                    }
                    .collect-btn {
                        anchor-width: 110;
                        anchor-height: 40;
                    }
                    .item-spacer {
                        anchor-height: 8;
                    }
                    .empty-message {
                        color: #666666;
                        font-size: 16;
                        text-align: center;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 60;
                    }
                    .back-btn {
                        anchor-width: 120;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .collect-all-btn {
                        anchor-width: 170;
                    }
                    .info-text {
                        color: #888888;
                        font-size: 13;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container bought-container" data-hyui-title="Bought Items">
                        <div class="container-contents">

                            <!-- Header -->
                            <div class="header-section">
                                <p class="header-title">Items Waiting for Collection</p>
                                <p class="header-count">""");
        html.append(displayItems.size());
        html.append("""
                 item(s)</p>
                            </div>

                            <!-- Items List -->
                            <div class="items-area">
                """);

        if (displayItems.isEmpty()) {
            html.append("""
                                <p id="empty-msg-1" class="empty-message">No items waiting for collection.</p>
                                <p id="empty-msg-2" class="empty-message" style="color: #555555;">Purchase items from the Auction House to see them here.</p>
                    """);
        } else {
            for (int i = 0; i < displayItems.size(); i++) {
                DisplayItem item = displayItems.get(i);
                html.append(buildItemRow(item, i));
                if (i < displayItems.size() - 1) {
                    html.append("<div id=\"item-spacer-").append(i).append("\" class=\"item-spacer\"></div>\n");
                }
            }
        }

        html.append("""
                            </div>

                            <!-- Info Text -->
                            <p id="expire-info" class="info-text">Items expire after 7 days if not collected.</p>

                            <!-- Footer -->
                            <div class="footer-section">
                                <button id="btn-close">Back</button>
                                <div class="spacer"></div>
                """);

        if (!displayItems.isEmpty()) {
            html.append("""
                                <button id="btn-collect-all">Collect All</button>
                    """);
        }

        html.append("""
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    private String buildItemRow(DisplayItem item, int index) {
        String rowClass = item.isExpiringSoon ? "item-row-expiring" : "item-row";
        String typeClass = item.purchaseType.contains("Buy") ? "type-buy" : "type-won";

        return """
                <div class="%s">
                    <div class="item-icon-area">
                        <span id="item-icon-%d" class="item-icon" data-hyui-item-id="%s"></span>
                    </div>
                    <div class="item-details">
                        <p id="item-name-%d" class="item-name">%s x%d</p>
                        <p id="item-info-%d" class="item-info">from %s</p>
                        <p id="item-price-%d" class="item-price">Paid: ◎%d</p>
                    </div>
                    <div class="item-date">
                        <p id="item-type-%d" class="item-type %s">%s</p>
                        <p id="item-date-%d" class="date-text">%s</p>
                %s
                    </div>
                    <button id="btn-collect-%d">Collect</button>
                </div>
                """.formatted(
                rowClass,
                index, escapeHtml(item.itemId),
                index, escapeHtml(item.itemName), item.quantity,
                index, escapeHtml(item.sellerName),
                index, item.pricePaid,
                index, typeClass, item.purchaseType,
                index, item.purchaseDate,
                item.isExpiringSoon ? "<p id=\"expiring-" + index + "\" class=\"expiring-text\">Expiring soon!</p>" : "",
                index
        );
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        LOG.atInfo().log("[BoughtItemsPage] open() called for player: " + playerName);
        LOG.atInfo().log("[BoughtItemsPage] Thread: " + Thread.currentThread().getName());

        this.username = username;
        this.playerName = playerName;
        this.player = player;
        this.store = store;

        this.playerManager = EconomyPlugin.getInstance().getPlayerManager(store);

        loadPendingItems(username);
        LOG.atInfo().log("[BoughtItemsPage] Loaded " + displayItems.size() + " pending items");

        LOG.atInfo().log("[BoughtItemsPage] Creating PageBuilder.pageForPlayer()...");
        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-close", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    LOG.atInfo().log("[BoughtItemsPage] btn-close (Back) CLICKED! Opening AuctionMainMenu directly");
                    new AuctionMainMenu().open(playerRef, store, username, playerName, player);
                });

        if (!displayItems.isEmpty()) {
            page = page.addEventListener("btn-collect-all", CustomUIEventBindingType.Activating, (data, ctx) -> {

                List<PlayerData.PendingItem> collected = playerManager.clearPendingItems(username);

                if (collected.isEmpty()) {
                    playerRef.sendMessage(Message.raw("No items to collect."));
                    return;
                }

                int totalItems = 0;
                int failedItems = 0;

                for (PlayerData.PendingItem pendingItem : collected) {
                    boolean success = giveItemToPlayer(pendingItem.itemId, pendingItem.quantity);
                    if (success) {
                        totalItems += pendingItem.quantity;
                    } else {
                        failedItems++;

                        playerManager.addPendingItem(username, pendingItem);
                    }
                }

                if (totalItems > 0) {
                    playerRef.sendMessage(Message.raw("Collected " + totalItems + " item(s)!"));
                }
                if (failedItems > 0) {
                    playerRef.sendMessage(Message.raw(failedItems + " item(s) couldn't be added - inventory may be full."));
                }

                open(playerRef, store, username, playerName, player);
            });

            for (int i = 0; i < displayItems.size(); i++) {
                final int index = i;
                final DisplayItem item = displayItems.get(i);

                page = page.addEventListener("btn-collect-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {

                    PlayerData.PendingItem removed = playerManager.removePendingItem(username, index);

                    if (removed != null) {
                        boolean success = giveItemToPlayer(removed.itemId, removed.quantity);
                        if (success) {
                            playerRef.sendMessage(Message.raw("Collected " + item.itemName + " x" + item.quantity + "!"));
                        } else {

                            playerManager.addPendingItem(username, removed);
                            playerRef.sendMessage(Message.raw("Couldn't add item to inventory - it may be full."));
                        }
                    } else {
                        playerRef.sendMessage(Message.raw("Failed to collect item."));
                    }

                    open(playerRef, store, username, playerName, player);
                });
            }
        }

        LOG.atInfo().log("[BoughtItemsPage] PageBuilder created, now calling page.open(store)...");
        page.open(store);
        LOG.atInfo().log("[BoughtItemsPage] page.open() completed");
    }

    private boolean giveItemToPlayer(String itemId, int quantity) {
        if (this.player == null) {
            LOG.atWarning().log("Cannot give item - player entity is null");
            return false;
        }
        return InventoryHelper.addItemToInventory(this.player, itemId, quantity);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
