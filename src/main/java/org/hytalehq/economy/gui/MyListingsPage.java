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

import java.util.ArrayList;
import java.util.List;

public class MyListingsPage {

    public static class ListingSlot {
        public final int slotIndex;
        public final boolean hasListing;
        public final String listingId;
        public final String itemId;
        public final String itemName;
        public final int quantity;
        public final long price;
        public final boolean isBidOnly;
        public final long currentBid;
        public final String timeRemaining;

        public ListingSlot(int slotIndex) {
            this.slotIndex = slotIndex;
            this.hasListing = false;
            this.listingId = null;
            this.itemId = null;
            this.itemName = null;
            this.quantity = 0;
            this.price = 0;
            this.isBidOnly = false;
            this.currentBid = 0;
            this.timeRemaining = null;
        }

        public ListingSlot(int slotIndex, AuctionListing listing) {
            this.slotIndex = slotIndex;
            this.hasListing = true;
            this.listingId = listing.getListingId();
            this.itemId = listing.getItemId();
            this.itemName = listing.getItemName();
            this.quantity = listing.getQuantity();
            this.price = listing.getBuyNowPrice();
            this.isBidOnly = listing.isAllowBidding();
            this.currentBid = listing.getCurrentBid();
            this.timeRemaining = listing.getTimeRemainingFormatted();
        }
    }

    private PageBuilder page;
    private String username;
    private String playerName;
    private Player player;
    private Store<EntityStore> store;
    private int maxSlots = 3;
    private double feePercent = 5.0;
    private List<ListingSlot> slots = new ArrayList<>();

    public MyListingsPage() {
    }

    private void loadPlayerListings(String username) {
        this.username = username;
        AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);

        this.maxSlots = adm.getMaxAuctionSlots(username);
        this.feePercent = adm.getListingFeePercent(username);

        List<AuctionListing> listings = adm.getPlayerListings(username);

        slots.clear();
        for (int i = 0; i < maxSlots; i++) {
            if (i < listings.size()) {
                slots.add(new ListingSlot(i, listings.get(i)));
            } else {
                slots.add(new ListingSlot(i));
            }
        }
    }

    private String buildHtml() {
        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .listings-container {
                        anchor-width: 850;
                        anchor-height: 620;
                    }
                    .header-row {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .header-title {
                        font-weight: bold;
                        font-size: 18;
                        flex-weight: 1;
                    }
                    .header-stats {
                        color: #aaaaaa;
                        font-size: 16;
                    }
                    .info-section {
                        layout-mode: TopScrolling;
                        anchor-height: 55;
                    }
                    .info-text {
                        color: #888888;
                        font-size: 14;
                        text-align: center;
                    }
                    .slots-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .listing-btn {
                        layout-mode: Left;
                        anchor-height: 60;
                    }
                    .listing-icon {
                        anchor-width: 48;
                        anchor-height: 48;
                    }
                    .listing-name {
                        flex-weight: 1;
                        font-size: 14;
                    }
                    .listing-price {
                        color: #ffcc00;
                        anchor-width: 150;
                        font-size: 14;
                    }
                    .listing-time {
                        color: #88ff88;
                        anchor-width: 120;
                        font-size: 14;
                    }
                    .listing-spacer {
                        anchor-height: 6;
                    }
                    .footer-row {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .fee-info {
                        color: #888888;
                        font-size: 14;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container listings-container" data-hyui-title="My Listings">
                        <div class="container-contents">

                            <div class="header-row">
                                <p class="header-title">Your Auction Slots</p>
                                <p id="slot-counter" class="header-stats">""");

        long usedSlots = slots.stream().filter(s -> s.hasListing).count();
        html.append(usedSlots).append(" / ").append(maxSlots).append(" used");
        html.append("""
                </p>
                            </div>

                            <div class="info-section">
                                <p class="info-text">Click an empty slot to see how to list an item.</p>
                                <p class="info-text">Click an active listing to view details or remove it.</p>
                            </div>

                            <div class="slots-list">
                """);

        for (int i = 0; i < slots.size(); i++) {
            ListingSlot slot = slots.get(i);
            html.append(buildSlotHtml(slot));
            if (i < slots.size() - 1) {
                html.append("<div id=\"spacer-").append(i).append("\" class=\"listing-spacer\"></div>\n");
            }
        }

        html.append("""
                            </div>

                            <div class="footer-row">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
                                <p class="fee-info">Listing fee: """).append((int) feePercent).append("""
                %</p>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    private String buildSlotHtml(ListingSlot slot) {
        String slotId = "slot-" + slot.slotIndex;

        if (slot.hasListing) {

            long displayPrice = slot.isBidOnly && slot.currentBid > 0 ? slot.currentBid : slot.price;
            String priceLabel = slot.isBidOnly ? "Bid: " : "";
            String timeRemaining = slot.timeRemaining != null ? slot.timeRemaining : "Unknown";

            return """
                    <button id="%s" class="listing-btn">
                        <span id="%s-icon" class="item-icon listing-icon" data-hyui-item-id="%s"></span>
                        <p id="%s-name" class="listing-name">%s x%d</p>
                        <p id="%s-price" class="listing-price">%s%d coins</p>
                        <p id="%s-time" class="listing-time">%s</p>
                    </button>
                    """.formatted(
                    slotId,
                    slotId, escapeHtml(slot.itemId),
                    slotId, escapeHtml(slot.itemName), slot.quantity,
                    slotId, priceLabel, displayPrice,
                    slotId, timeRemaining
            );
        } else {

            return """
                    <button id="%s" class="custom-textbutton" style="anchor-height: 45;"
                            data-hyui-default-bg="@EmptySlotBg"
                            data-hyui-hovered-bg="@EmptySlotHoveredBg">+ Empty Slot %d</button>
                    """.formatted(slotId, slot.slotIndex + 1);
        }
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        this.username = username;
        this.playerName = playerName;
        this.player = player;
        this.store = store;

        loadPlayerListings(username);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new AuctionMainMenu().open(playerRef, store, username, playerName, player);
                });

        for (int i = 0; i < maxSlots; i++) {
            final int slotIndex = i;
            final ListingSlot slot = i < slots.size() ? slots.get(i) : new ListingSlot(i);

            page = page.addEventListener("slot-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                if (slot.hasListing) {

                    new EditListingPage(slot, username).open(playerRef, store, username, playerName, player);
                } else {

                    ctx.getPage().ifPresent(p -> p.close());
                    playerRef.sendMessage(Message.raw(""));
                    playerRef.sendMessage(Message.raw("To list an item for sale:"));
                    playerRef.sendMessage(Message.raw("1. Hold the item you want to sell in your hand"));
                    playerRef.sendMessage(Message.raw("2. Type /ah list"));
                    playerRef.sendMessage(Message.raw(""));
                }
            });
        }

        page.open(store);
    }
}
