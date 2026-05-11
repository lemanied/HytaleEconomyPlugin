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

public class EditPriceDialog {

    private final MyListingsPage.ListingSlot listingSlot;
    private final String username;
    private String playerName;
    private Player player;
    private Store<EntityStore> store;
    private PageBuilder page;

    public EditPriceDialog(MyListingsPage.ListingSlot listingSlot, String username) {
        this.listingSlot = listingSlot;
        this.username = username;
    }

    private String buildHtml() {
        return """
                <style>
                    .edit-price-container {
                        anchor-width: 480;
                        anchor-height: 340;
                    }
                    .info-section {
                        layout-mode: TopScrolling;
                        anchor-height: 80;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 18;
                    }
                    .current-price {
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .form-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .form-row {
                        layout-mode: Left;
                        anchor-height: 60;
                    }
                    .form-label {
                        anchor-width: 150;
                        font-size: 16;
                    }
                    .form-input {
                        flex-weight: 1;
                    }
                    .warning-text {
                        color: #ff8888;
                        font-size: 13;
                    }
                    .button-section {
                        layout-mode: Left;
                        anchor-height: 60;
                    }
                    .cancel-btn {
                        anchor-width: 130;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .save-btn {
                        anchor-width: 120;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container edit-price-container" data-hyui-title="Edit Price">
                        <div class="container-contents">

                            <!-- Item Info -->
                            <div class="info-section">
                                <p class="item-name">""" + listingSlot.itemName + """
                </p>
                                <p class="current-price">Current Price: ◎""" + listingSlot.price + """
                </p>
                            </div>

                            <!-- Price Input -->
                            <div class="form-section">
                                <div class="form-row">
                                    <p class="form-label">New Price (◎):</p>
                                    <input id="price-input" type="number" value="newPrice"
                                           class="form-input" format="###,###" min="1" max="999999999"
                                           placeholder="Enter new price...">
                                </div>
                """ + (listingSlot.isBidOnly ? """
                                <p class="warning-text">Note: This will change the Buy Now price. Starting bid cannot be changed.</p>
                """ : "") + """
                            </div>

                            <!-- Buttons -->
                            <div class="button-section">
                                <button id="btn-cancel">Cancel</button>
                                <div class="spacer"></div>
                                <button id="btn-save">Save Price</button>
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

        AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
        AuctionListing listing = adm.getListing(listingSlot.listingId);

        if (listing != null && listing.hasBids()) {
            playerRef.sendMessage(Message.raw("Cannot edit price - listing has active bids!"));
            new EditListingPage(listingSlot, username).open(playerRef, store, username, playerName, player);
            return;
        }

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-cancel", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new EditListingPage(listingSlot, username).open(playerRef, store, username, playerName, player);
                })
                .addEventListener("btn-save", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    ctx.getValue("newPrice", Number.class).ifPresentOrElse(
                            priceValue -> {
                                long newPrice = priceValue.longValue();

                                if (newPrice <= 0) {
                                    playerRef.sendMessage(Message.raw("Price must be greater than 0!"));
                                    return;
                                }

                                AuctionListing currentListing = adm.getListing(listingSlot.listingId);
                                if (currentListing == null) {
                                    playerRef.sendMessage(Message.raw("Listing no longer exists!"));
                                    new MyListingsPage().open(playerRef, store, username, playerName, player);
                                    return;
                                }

                                if (currentListing.hasBids()) {
                                    playerRef.sendMessage(Message.raw("Cannot edit price - listing has active bids!"));
                                    new EditListingPage(listingSlot, username).open(playerRef, store, username, playerName, player);
                                    return;
                                }

                                currentListing.setBuyNowPrice(newPrice);
                                adm.save();

                                playerRef.sendMessage(Message.raw("Price updated to ◎" + newPrice + "!"));
                                new MyListingsPage().open(playerRef, store, username, playerName, player);
                            },
                            () -> playerRef.sendMessage(Message.raw("Please enter a valid price!"))
                    );
                });

        page.open(store);
    }
}
