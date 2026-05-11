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
import org.hytalehq.economy.data.AuctionDataManager;
import org.hytalehq.economy.data.AuctionListing;
import org.hytalehq.economy.data.PlayerDataManager;
import org.hytalehq.economy.util.DebugLogger;

public class ListingDetailPage {

    private final AuctionListing listing;
    private final String viewerUsername;
    private String viewerName;
    private Player player;
    private Store<EntityStore> store;
    private PageBuilder page;
    private long playerBalance;
    private PlayerDataManager playerManager;

    public ListingDetailPage(AuctionListing listing, String viewerUsername) {
        this.listing = listing;
        this.viewerUsername = viewerUsername;

        this.playerBalance = 0;
    }

    private String buildHtml() {
        DebugLogger.log("ListingDetail", "buildHtml() - START");
        String timeRemaining = listing.getTimeRemainingFormatted();
        DebugLogger.log("ListingDetail", "buildHtml() - timeRemaining=" + timeRemaining);
        String timeClass = timeRemaining.contains("m") && !timeRemaining.contains("h")
                ? "color: #ff8888;" : "color: #88ff88;";
        DebugLogger.log("ListingDetail", "buildHtml() - timeClass=" + timeClass);
        long minCost = listing.isAllowBidding() ? listing.getMinimumBid() : listing.getBuyNowPrice();
        DebugLogger.log("ListingDetail", "buildHtml() - minCost=" + minCost + ", allowBidding=" + listing.isAllowBidding());
        boolean canAfford = playerBalance >= minCost;
        DebugLogger.log("ListingDetail", "buildHtml() - canAfford=" + canAfford + " (balance=" + playerBalance + ")");
        String buyBtnStyle = canAfford ? "" : "opacity: 0.5;";
        DebugLogger.log("ListingDetail", "buildHtml() - buyBtnStyle=" + buyBtnStyle);

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .detail-container {
                        anchor-width: 600;
                        anchor-height: 580;
                    }
                    .item-section {
                        layout-mode: Left;
                        anchor-height: 110;
                    }
                    .item-icon-area {
                        anchor-width: 110;
                        anchor-height: 110;
                        layout-mode: TopScrolling;
                    }
                    .item-icon-large {
                        anchor-width: 80;
                        anchor-height: 80;
                    }
                    .item-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 22;
                    }
                    .item-quantity {
                        color: #aaaaaa;
                        font-size: 16;
                    }
                    .item-category {
                        color: #6688aa;
                        font-size: 14;
                    }
                    .seller-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .seller-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .seller-label {
                        color: #888888;
                        font-size: 14;
                    }
                    .seller-name {
                        font-weight: bold;
                        font-size: 16;
                    }
                    .price-section {
                        layout-mode: TopScrolling;
                        anchor-height: 90;
                    }
                    .price-row {
                        layout-mode: Left;
                        anchor-height: 40;
                    }
                    .price-label {
                        anchor-width: 170;
                        color: #aaaaaa;
                        font-size: 16;
                    }
                    .price-value {
                        flex-weight: 1;
                        color: #ffcc00;
                        font-weight: bold;
                        font-size: 20;
                    }
                    .time-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .time-label {
                        color: #888888;
                        font-size: 16;
                        anchor-width: 170;
                    }
                    .time-value {
                        flex-weight: 1;
                        font-size: 18;
                        font-weight: bold;
                    }
                    .bid-section {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .bid-label {
                        anchor-width: 170;
                        font-size: 16;
                    }
                    .bid-input {
                        flex-weight: 1;
                    }
                    .balance-section {
                        layout-mode: Left;
                        anchor-height: 40;
                    }
                    .balance-label {
                        color: #888888;
                        font-size: 14;
                    }
                    .balance-value {
                        color: #88ff88;
                        font-size: 14;
                        font-weight: bold;
                    }
                    .insufficient-funds {
                        color: #ff8888;
                    }
                    .button-section {
                        layout-mode: Left;
                        anchor-height: 60;
                    }
                    .back-btn {
                        anchor-width: 120;
                        anchor-height: 45;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .action-btn {
                        anchor-width: 160;
                        anchor-height: 45;
                        margin-left: 10;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container detail-container" data-hyui-title="Listing Details">
                        <div class="container-contents">

                            <!-- Item Display -->
                            <div class="item-section">
                                <div class="item-icon-area">
                                    <span id="detail-icon" class="item-icon item-icon-large" data-hyui-item-id=\"""");
        html.append(escapeHtml(listing.getItemId()));
        html.append("""
                "></span>
                                </div>
                                <div class="item-info">
                                    <p id="detail-name" class="item-name">""");
        html.append(escapeHtml(listing.getItemName()));
        html.append("""
                </p>
                                    <p id="detail-quantity" class="item-quantity">Quantity: """);
        html.append(listing.getQuantity());
        html.append("""
                </p>
                                    <p id="detail-category" class="item-category">Category: """);
        html.append(escapeHtml(listing.getCategory()));
        html.append("""
                </p>
                                </div>
                            </div>

                            <!-- Seller Info -->
                            <div class="seller-section">
                                <div class="seller-info">
                                    <p id="seller-label" class="seller-label">Sold by:</p>
                                    <p id="seller-name" class="seller-name">""");
        html.append(escapeHtml(listing.getSellerName()));
        html.append("""
                </p>
                                </div>
                            </div>

                            <!-- Price Section -->
                            <div class="price-section">
                """);

        if (listing.isAllowBidding()) {
            html.append("""
                                <div class="price-row">
                                    <p class="price-label">Current Bid:</p>
                                    <p class="price-value">◎""");
            html.append(listing.getCurrentBid() > 0 ? listing.getCurrentBid() : listing.getStartingBid());
            html.append("""
                </p>
                                </div>
                                <div class="price-row">
                                    <p class="price-label">Buy Now Price:</p>
                                    <p class="price-value">◎""");
            html.append(listing.getBuyNowPrice());
            html.append("""
                </p>
                                </div>
                    """);
        } else {
            html.append("""
                                <div class="price-row">
                                    <p class="price-label">Price:</p>
                                    <p class="price-value">◎""");
            html.append(listing.getBuyNowPrice());
            html.append("""
                </p>
                                </div>
                    """);
        }

        html.append("""
                            </div>

                            <!-- Time Remaining -->
                            <div class="time-section">
                                <p class="time-label">Time Remaining:</p>
                                <p class="time-value" style=\"""");
        html.append(timeClass);
        html.append("\">");
        html.append(timeRemaining);
        html.append("""
                                </p>
                            </div>
                """);

        if (listing.isAllowBidding()) {
            long minBid = listing.getMinimumBid();
            html.append("""
                            <!-- Bid Input -->
                            <div class="bid-section">
                                <p class="bid-label">Your Bid (min ◎""");
            html.append(minBid);
            html.append("""
                ):</p>
                                <input id="bid-input" type="number" value="bidAmount" class="bid-input" format="###,###">
                            </div>
                """);
        }

        html.append("""
                            <!-- Balance Display -->
                            <div class="balance-section">
                                <p class="balance-label">Your Balance: </p>
                                <p class=\"""");
        html.append(canAfford ? "balance-value" : "balance-value insufficient-funds");
        html.append("\">◎");
        html.append(playerBalance);
        html.append("""
                                </p>
                """);
        if (!canAfford) {
            html.append("<p class=\"insufficient-funds\"> (Insufficient funds)</p>");
        }
        html.append("""
                            </div>

                            <!-- Action Buttons -->
                            <div class="button-section">
                                <button id="btn-back" class="back-btn">Back</button>
                                <div class="spacer"></div>
                """);

        if (listing.isAllowBidding()) {
            html.append("                            <button id=\"btn-bid\" class=\"action-btn\" style=\"");
            html.append(buyBtnStyle);
            html.append("\">Place Bid</button>\n");
            html.append("                            <button id=\"btn-buy-now\" class=\"action-btn\">Buy Now (");
            html.append(listing.getBuyNowPrice());
            html.append(")</button>\n");
        } else {
            html.append("                            <button id=\"btn-buy\" class=\"action-btn\" style=\"");
            html.append(buyBtnStyle);
            html.append("\">Buy Now</button>\n");
        }

        html.append("""
                            </div>

                        </div>
                    </div>
                </div>
                """);

        String result = html.toString();
        DebugLogger.log("ListingDetail", "buildHtml() - END, totalLength=" + result.length());

        if (DebugLogger.isDebugEnabled()) {

            if (result.contains("\n\"") || result.contains("\n'>")) {
                DebugLogger.log("ListingDetail", "WARNING: HTML may contain newlines inside attribute values!");
            }

            int timeIdx = result.indexOf("time-value");
            if (timeIdx > 0) {
                int start = Math.max(0, timeIdx - 20);
                int end = Math.min(result.length(), timeIdx + 100);
                DebugLogger.log("ListingDetail", "Time section snippet: " + result.substring(start, end).replace("\n", "\\n"));
            }

            int bidIdx = result.indexOf("bid-input");
            if (bidIdx > 0) {
                int start = Math.max(0, bidIdx - 20);
                int end = Math.min(result.length(), bidIdx + 150);
                DebugLogger.log("ListingDetail", "Bid input snippet: " + result.substring(start, end).replace("\n", "\\n"));
            }

            int balIdx = result.indexOf("balance-value");
            if (balIdx > 0) {
                int start = Math.max(0, balIdx - 20);
                int end = Math.min(result.length(), balIdx + 80);
                DebugLogger.log("ListingDetail", "Balance section snippet: " + result.substring(start, end).replace("\n", "\\n"));
            }
        }

        return result;
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        long openStart = System.nanoTime();
        DebugLogger.logAlways("ListingDetail", "========== open() START for " + playerName + " ==========");
        DebugLogger.logThread("ListingDetail", "open() called");
        DebugLogger.log("ListingDetail", "Listing: id=" + listing.getListingId() + ", itemId=" + listing.getItemId() + ", name=" + listing.getItemName());

        this.viewerName = playerName;
        this.player = player;
        this.store = store;

        DebugLogger.log("ListingDetail", "Getting PlayerDataManager...");
        this.playerManager = EconomyPlugin.getInstance().getPlayerManager(store);
        DebugLogger.log("ListingDetail", "Getting balance...");
        this.playerBalance = playerManager.getBalance(viewerUsername);
        DebugLogger.log("ListingDetail", "Player balance: " + playerBalance);

        DebugLogger.log("ListingDetail", "Building HTML...");
        long htmlStart = System.nanoTime();
        String html = buildHtml();
        DebugLogger.logTiming("ListingDetail", "buildHtml() completed, length=" + html.length(), htmlStart);
        DebugLogger.logHtml("ListingDetail", html);

        DebugLogger.log("ListingDetail", "Creating PageBuilder...");
        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.log("ListingDetail", "EVENT: btn-back clicked");
                    new AuctionBrowsePage().open(playerRef, store, viewerUsername, viewerName, player);
                });

        DebugLogger.log("ListingDetail", "Adding action button listeners (allowBidding=" + listing.isAllowBidding() + ")");
        if (listing.isAllowBidding()) {

            page = page.addEventListener("btn-bid", CustomUIEventBindingType.Activating, (data, ctx) -> {
                DebugLogger.log("ListingDetail", "EVENT: btn-bid clicked");
                ctx.getValue("bidAmount", Number.class).ifPresentOrElse(
                        bidValue -> {
                            long bid = bidValue.longValue();
                            long minBid = listing.getMinimumBid();

                            if (bid < minBid) {
                                playerRef.sendMessage(Message.raw("Bid must be at least ◎" + minBid));
                                return;
                            }

                            long currentBalance = playerManager.getBalance(viewerUsername);
                            if (bid > currentBalance) {
                                playerRef.sendMessage(Message.raw("Insufficient funds! You have ◎" + currentBalance));
                                return;
                            }

                            if (listing.isSellerMatch(viewerUsername)) {
                                playerRef.sendMessage(Message.raw("You cannot bid on your own listing!"));
                                return;
                            }

                            AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
                            boolean success = adm.placeBid(listing.getListingId(), viewerUsername, viewerName, bid);

                            if (success) {
                                playerRef.sendMessage(Message.raw("Bid placed! Your bid: ◎" + bid));
                                playerRef.sendMessage(Message.raw("Your coins are held until the auction ends."));
                                playerRef.sendMessage(Message.raw("You will be refunded if outbid."));
                            } else {
                                playerRef.sendMessage(Message.raw("Failed to place bid. The listing may have ended."));
                            }

                            new AuctionBrowsePage().open(playerRef, store, viewerUsername, viewerName, player);
                        },
                        () -> playerRef.sendMessage(Message.raw("Please enter a bid amount!"))
                );
            });

            page = page.addEventListener("btn-buy-now", CustomUIEventBindingType.Activating, (data, ctx) -> {
                DebugLogger.log("ListingDetail", "EVENT: btn-buy-now clicked");
                long price = listing.getBuyNowPrice();
                long currentBalance = playerManager.getBalance(viewerUsername);

                if (currentBalance < price) {
                    playerRef.sendMessage(Message.raw("Insufficient funds! Need ◎" + price + ", you have ◎" + currentBalance));
                    return;
                }

                if (listing.isSellerMatch(viewerUsername)) {
                    playerRef.sendMessage(Message.raw("You cannot buy your own listing!"));
                    return;
                }

                AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
                boolean success = adm.buyNow(listing.getListingId(), viewerUsername, viewerName);

                if (success) {
                    playerRef.sendMessage(Message.raw("Purchase successful! Paid ◎" + price));
                    playerRef.sendMessage(Message.raw("Item sent to your Bought Items."));
                } else {
                    playerRef.sendMessage(Message.raw("Purchase failed. The listing may no longer be available."));
                }

                new BoughtItemsPage().open(playerRef, store, viewerUsername, viewerName, player);
            });
        } else {

            page = page.addEventListener("btn-buy", CustomUIEventBindingType.Activating, (data, ctx) -> {
                DebugLogger.log("ListingDetail", "EVENT: btn-buy clicked");
                long price = listing.getBuyNowPrice();
                long currentBalance = playerManager.getBalance(viewerUsername);

                if (currentBalance < price) {
                    playerRef.sendMessage(Message.raw("Insufficient funds! Need ◎" + price + ", you have ◎" + currentBalance));
                    return;
                }

                if (listing.isSellerMatch(viewerUsername)) {
                    playerRef.sendMessage(Message.raw("You cannot buy your own listing!"));
                    return;
                }

                AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
                boolean success = adm.buyNow(listing.getListingId(), viewerUsername, viewerName);

                if (success) {
                    playerRef.sendMessage(Message.raw("Purchase successful! Paid ◎" + price));
                    playerRef.sendMessage(Message.raw("Item sent to your Bought Items."));
                } else {
                    playerRef.sendMessage(Message.raw("Purchase failed. The listing may no longer be available."));
                }

                new BoughtItemsPage().open(playerRef, store, viewerUsername, viewerName, player);
            });
        }

        DebugLogger.logTiming("ListingDetail", "All event listeners added", openStart);
        DebugLogger.logAlways("ListingDetail", "Calling page.open(store)...");
        long pageOpenStart = System.nanoTime();
        page.open(store);
        DebugLogger.logTiming("ListingDetail", "page.open(store) returned", pageOpenStart);
        DebugLogger.logAlways("ListingDetail", "========== open() END for " + playerName + " ==========");
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
