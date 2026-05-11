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

public class EditListingPage {

    private final MyListingsPage.ListingSlot listing;
    private final String username;
    private String playerName;
    private Player player;
    private Store<EntityStore> store;
    private PageBuilder page;

    public EditListingPage(MyListingsPage.ListingSlot listing, String username) {
        this.listing = listing;
        this.username = username;
    }

    private String buildHtml() {
        String typeLabel = listing.isBidOnly ? "Auction (Bids)" : "Fixed Price";
        String priceLabel = listing.isBidOnly ? "Current Bid" : "Price";
        long displayPrice = listing.isBidOnly && listing.currentBid > 0 ? listing.currentBid : listing.price;
        String safeItemId = escapeHtml(listing.itemId);
        String safeItemName = escapeHtml(listing.itemName);

        return """
                <style>
                    .edit-container {
                        anchor-width: 550;
                        anchor-height: 480;
                    }
                    .item-display {
                        layout-mode: Left;
                        anchor-height: 100;
                    }
                    .item-icon-area {
                        anchor-width: 100;
                        anchor-height: 100;
                    }
                    .item-icon {
                        anchor-width: 72;
                        anchor-height: 72;
                    }
                    .item-details {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 20;
                    }
                    .item-quantity {
                        color: #aaaaaa;
                        font-size: 16;
                    }
                    .info-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .info-row {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .info-label {
                        anchor-width: 160;
                        color: #888888;
                        font-size: 16;
                    }
                    .info-value {
                        flex-weight: 1;
                        font-size: 16;
                    }
                    .price-value {
                        color: #ffcc00;
                        font-weight: bold;
                    }
                    .time-value {
                        color: #88ff88;
                    }
                    .warning-section {
                        layout-mode: TopScrolling;
                        anchor-height: 60;
                    }
                    .warning-text {
                        color: #ffcc00;
                        font-size: 12;
                        text-align: center;
                    }
                    .button-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container edit-container" data-hyui-title="Listing Details">
                        <div class="container-contents">

                            <!-- Item Display -->
                            <div class="item-display">
                                <div class="item-icon-area">
                                    <span id="listing-icon" class="item-icon" data-hyui-item-id=\"""" + safeItemId + """
                \"></span>
                                </div>
                                <div class="item-details">
                                    <p id="listing-name" class="item-name">""" + safeItemName + """
                </p>
                                    <p id="listing-quantity" class="item-quantity">Quantity: """ + listing.quantity + """
                </p>
                                </div>
                            </div>

                            <!-- Listing Info -->
                            <div class="info-section">
                                <div class="info-row">
                                    <p class="info-label">Sale Type:</p>
                                    <p class="info-value">""" + typeLabel + """
                </p>
                                </div>
                                <div class="info-row">
                                    <p class="info-label">""" + priceLabel + """
                :</p>
                                    <p class="info-value price-value">""" + displayPrice + """
                 coins</p>
                                </div>
                """ + (listing.isBidOnly && listing.price > 0 ? """
                                <div class="info-row">
                                    <p class="info-label">Buy Now Price:</p>
                                    <p class="info-value price-value">""" + listing.price + """
                 coins</p>
                                </div>
                """ : "") + """
                                <div class="info-row">
                                    <p class="info-label">Time Remaining:</p>
                                    <p class="info-value time-value">""" + (listing.timeRemaining != null ? listing.timeRemaining : "Unknown") + """
                </p>
                                </div>
                            </div>

                """ + (listing.isBidOnly && listing.currentBid > 0 ? """
                            <!-- Warning for active bids -->
                            <div class="warning-section">
                                <p class="warning-text">This listing has active bids.</p>
                                <p class="warning-text">You cannot cancel it until the auction ends.</p>
                            </div>
                """ : "") + """

                            <!-- Action Buttons -->
                            <div class="button-section">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
                                <button id="btn-cancel-listing">Remove Listing</button>
                            </div>

                        </div>
                    </div>
                </div>
                """;
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        this.playerName = playerName;
        this.player = player;
        this.store = store;

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new MyListingsPage().open(playerRef, store, username, playerName, player);
                })
                .addEventListener("btn-cancel-listing", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    if (listing.listingId == null) {
                        playerRef.sendMessage(Message.raw("Invalid listing."));
                        return;
                    }

                    AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
                    AuctionListing auctionListing = adm.getListing(listing.listingId);

                    if (auctionListing != null && auctionListing.hasBids()) {
                        playerRef.sendMessage(Message.raw("Cannot cancel a listing with active bids!"));
                        playerRef.sendMessage(Message.raw("Wait for the auction to end."));
                        return;
                    }

                    boolean success = adm.cancelListing(listing.listingId, username);

                    if (success) {
                        playerRef.sendMessage(Message.raw(""));
                        playerRef.sendMessage(Message.raw("Listing cancelled!"));
                        playerRef.sendMessage(Message.raw("Your item has been sent to Bought Items for collection."));
                        playerRef.sendMessage(Message.raw(""));
                        new MyListingsPage().open(playerRef, store, username, playerName, player);
                    } else {
                        playerRef.sendMessage(Message.raw("Failed to cancel listing."));
                    }
                });

        page.open(store);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
