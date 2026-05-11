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
import org.hytalehq.economy.util.InventoryHelper;

public class CreateListingPage {

    private final String username;
    private String playerName;
    private PageBuilder page;
    private Store<EntityStore> store;

    private final String itemId;
    private final String itemName;
    private final int maxQuantity;
    private final String category;
    private final int sourceSlot;

    private double feePercent = 5.0;

    public CreateListingPage(String username, String itemId, String itemName, int maxQuantity, String category, int sourceSlot) {
        this.username = username;
        this.itemId = itemId;
        this.itemName = itemName;
        this.maxQuantity = maxQuantity;
        this.category = category != null ? category : "MISC";
        this.sourceSlot = sourceSlot;
    }

    private String buildHtml() {
        return String.format("""
                <style>
                    .create-container {
                        anchor-width: 580;
                        anchor-height: 520;
                    }
                    .item-section {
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
                    .item-info-area {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 18;
                    }
                    .item-detail {
                        color: #888888;
                        font-size: 14;
                    }
                    .form-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .form-row {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .form-label {
                        anchor-width: 160;
                        font-size: 16;
                    }
                    .form-input {
                        flex-weight: 1;
                    }
                    .form-hint {
                        color: #666666;
                        font-size: 11;
                        anchor-width: 100;
                    }
                    .fee-section {
                        layout-mode: TopScrolling;
                        anchor-height: 40;
                        background-color: #2a2a3e 4;
                    }
                    .fee-text {
                        color: #888888;
                        font-size: 12;
                        text-align: center;
                    }
                    .button-row {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container create-container" data-hyui-title="Create Listing">
                        <div class="container-contents">

                            <!-- Item Display -->
                            <div class="item-section">
                                <div class="item-icon-area">
                                    <span id="create-icon" class="item-icon" data-hyui-item-id="%s"></span>
                                </div>
                                <div class="item-info-area">
                                    <p id="create-name" class="item-name">%s</p>
                                    <p id="create-available" class="item-detail">In hand: %d available</p>
                                    <p id="create-category" class="item-detail">Category: %s</p>
                                </div>
                            </div>

                            <!-- Form Section -->
                            <div class="form-section">
                                <!-- Price Input -->
                                <div class="form-row">
                                    <p class="form-label">Price (coins):</p>
                                    <input id="price-input" type="text" value="100" class="form-input">
                                </div>

                                <!-- Quantity Input -->
                                <div class="form-row">
                                    <p class="form-label">Quantity:</p>
                                    <input id="quantity-input" type="text" value="%d" class="form-input">
                                    <p class="form-hint">Max: %d</p>
                                </div>

                                <!-- Duration Selection -->
                                <div class="form-row">
                                    <p class="form-label">Duration:</p>
                                    <select id="duration-select" class="form-input" value="24">
                                        <option value="12">12 hours</option>
                                        <option value="24">24 hours</option>
                                        <option value="48">48 hours</option>
                                        <option value="72">72 hours</option>
                                    </select>
                                </div>

                                <!-- Sale Type Selection -->
                                <div class="form-row">
                                    <p class="form-label">Sale Type:</p>
                                    <select id="type-select" class="form-input" value="FIXED">
                                        <option value="FIXED">Fixed Price</option>
                                        <option value="BID">Allow Bidding</option>
                                    </select>
                                </div>
                            </div>

                            <!-- Fee Info -->
                            <div class="fee-section">
                                <p class="fee-text">Listing fee: %d%% of sale price (deducted when sold)</p>
                            </div>

                            <!-- Action Buttons -->
                            <div class="button-row">
                                <button id="btn-cancel">Cancel</button>
                                <div class="spacer"></div>
                                <button id="btn-create">Create Listing</button>
                            </div>

                        </div>
                    </div>
                </div>
                """, itemId, itemName, maxQuantity, category, maxQuantity, maxQuantity, (int) feePercent);
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        this.playerName = playerName;
        this.store = store;

        try {
            this.feePercent = EconomyPlugin.getInstance().getAuctionManager(store).getListingFeePercent(username);
        } catch (Exception e) {
            this.feePercent = 5.0;
        }

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-cancel", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    ctx.getPage().ifPresent(p -> p.close());
                    playerRef.sendMessage(Message.raw("Listing cancelled."));
                })
                .addEventListener("btn-create", CustomUIEventBindingType.Activating, (data, ctx) -> {

                    long price;
                    int quantity;
                    int duration;
                    try {
                        String priceStr = ctx.getValue("price-input", String.class).orElse("100");
                        price = Long.parseLong(priceStr.trim());
                    } catch (NumberFormatException e) {
                        playerRef.sendMessage(Message.raw("Invalid price. Please enter a number."));
                        return;
                    }
                    try {
                        String quantityStr = ctx.getValue("quantity-input", String.class).orElse(String.valueOf(maxQuantity));
                        quantity = Integer.parseInt(quantityStr.trim());
                    } catch (NumberFormatException e) {
                        playerRef.sendMessage(Message.raw("Invalid quantity. Please enter a number."));
                        return;
                    }
                    try {
                        String durationStr = ctx.getValue("duration-select", String.class).orElse("24");
                        duration = Integer.parseInt(durationStr.trim());
                    } catch (NumberFormatException e) {
                        duration = 24;
                    }
                    String saleType = ctx.getValue("type-select", String.class)
                            .orElse("FIXED");

                    if (price < 1) {
                        playerRef.sendMessage(Message.raw("Price must be at least 1 coin."));
                        return;
                    }

                    if (quantity < 1 || quantity > maxQuantity) {
                        playerRef.sendMessage(Message.raw("Quantity must be between 1 and " + maxQuantity + "."));
                        return;
                    }

                    AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
                    int currentSlots = adm.getPlayerListingCount(username);
                    int maxSlots = adm.getMaxAuctionSlots(username);

                    if (currentSlots >= maxSlots) {
                        playerRef.sendMessage(Message.raw("You have no available auction slots!"));
                        playerRef.sendMessage(Message.raw("Remove an existing listing or upgrade your rank."));
                        return;
                    }

                    boolean itemRemoved = removeItemFromInventory(player, quantity);
                    if (!itemRemoved) {
                        playerRef.sendMessage(Message.raw("Failed to list item - it may have been moved or changed."));
                        return;
                    }

                    boolean allowBidding = "BID".equals(saleType);
                    long startingBid = allowBidding ? Math.max(1, price / 2) : 0;

                    AuctionListing listing = adm.createListing(
                            username,
                            playerName,
                            itemId,
                            itemName,
                            quantity,
                            price,
                            allowBidding,
                            startingBid,
                            category,
                            duration
                    );

                    if (listing != null) {
                        ctx.getPage().ifPresent(p -> p.close());
                        playerRef.sendMessage(Message.raw(""));
                        playerRef.sendMessage(Message.raw("Listing created successfully!"));
                        playerRef.sendMessage(Message.raw("Item: " + itemName + " x" + quantity));
                        playerRef.sendMessage(Message.raw("Price: " + price + " coins"));
                        playerRef.sendMessage(Message.raw("Duration: " + duration + " hours"));
                        if (allowBidding) {
                            playerRef.sendMessage(Message.raw("Type: Auction (starting bid: " + startingBid + ")"));
                        } else {
                            playerRef.sendMessage(Message.raw("Type: Fixed Price"));
                        }
                        playerRef.sendMessage(Message.raw(""));
                    } else {

                        restoreItemToInventory(player, quantity);
                        playerRef.sendMessage(Message.raw("Failed to create listing. You may have reached your slot limit."));
                    }
                });

        page.open(store);
    }

    private boolean removeItemFromInventory(Player player, int quantityToRemove) {
        return InventoryHelper.removeItemFromSlot(player, sourceSlot, itemId, quantityToRemove);
    }

    private void restoreItemToInventory(Player player, int quantity) {
        InventoryHelper.addItemToInventory(player, itemId, quantity);
    }
}
