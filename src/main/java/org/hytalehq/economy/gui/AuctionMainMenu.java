package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.util.DebugLogger;

public class AuctionMainMenu {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    private static final String HTML = """
            <style>
                .menu-container {
                    anchor-width: 500;
                    anchor-height: 400;
                }
                .menu-button {
                    anchor-height: 55;
                }
                .button-spacer {
                    anchor-height: 16;
                }
            </style>
            <div class="page-overlay">
                <div class="decorated-container menu-container" data-hyui-title="Auction House">
                    <div class="container-contents">

                        <button id="btn-my-listings">My Listings</button>

                        <div class="button-spacer"></div>

                        <button id="btn-browse">Browse Auctions</button>

                        <div class="button-spacer"></div>

                        <button id="btn-bought-items">Bought Items</button>

                    </div>
                </div>
            </div>
            """;

    private PageBuilder page;
    private Player player;

    public AuctionMainMenu() {

    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        long openStart = System.nanoTime();
        DebugLogger.logAlways("AuctionMainMenu", "========== open() START for " + playerName + " ==========");
        DebugLogger.logThread("AuctionMainMenu", "open() called");

        this.player = player;

        DebugLogger.log("AuctionMainMenu", "Creating PageBuilder.pageForPlayer()...");
        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(HTML)
                .addEventListener("btn-my-listings", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.logAlways("AuctionMainMenu", "EVENT: btn-my-listings CLICKED! Opening MyListingsPage...");
                    new MyListingsPage().open(playerRef, store, username, playerName, player);
                })
                .addEventListener("btn-browse", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.logAlways("AuctionMainMenu", "EVENT: btn-browse CLICKED! Opening AuctionBrowsePage...");
                    new AuctionBrowsePage().open(playerRef, store, username, playerName, player);
                })
                .addEventListener("btn-bought-items", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.logAlways("AuctionMainMenu", "EVENT: btn-bought-items CLICKED! Opening BoughtItemsPage...");
                    new BoughtItemsPage().open(playerRef, store, username, playerName, player);
                });

        DebugLogger.log("AuctionMainMenu", "PageBuilder created, now calling page.open(store)...");
        page.open(store);
        DebugLogger.logTiming("AuctionMainMenu", "page.open() completed", openStart);
        DebugLogger.logAlways("AuctionMainMenu", "========== open() END ==========");
    }
}
