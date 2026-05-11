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
import org.hytalehq.economy.util.DebugLogger;

import java.util.ArrayList;
import java.util.List;

public class AuctionBrowsePage {

    private static final int ITEMS_PER_PAGE = 8;

    public enum SortOption {
        PRICE_LOW("Price: Low to High"),
        PRICE_HIGH("Price: High to Low"),
        ENDING_SOON("Ending Soon"),
        NEWEST("Newest First");

        public final String label;
        SortOption(String label) { this.label = label; }

        public AuctionDataManager.SortOption toDataSort() {
            return switch (this) {
                case PRICE_LOW -> AuctionDataManager.SortOption.PRICE_LOW;
                case PRICE_HIGH -> AuctionDataManager.SortOption.PRICE_HIGH;
                case ENDING_SOON -> AuctionDataManager.SortOption.ENDING_SOON;
                case NEWEST -> AuctionDataManager.SortOption.NEWEST;
            };
        }
    }

    public enum Category {
        ALL("All Items"),
        WEAPONS("Weapons"),
        TOOLS("Tools"),
        ARMOR("Armor"),
        RESOURCES("Resources"),
        FURNITURE("Furniture"),
        MISC("Miscellaneous");

        public final String label;
        Category(String label) { this.label = label; }
    }

    private PageBuilder page;
    private String viewerUsername;
    private String viewerName;
    private Player player;
    private Store<EntityStore> store;
    private int currentPage = 0;
    private SortOption currentSort = SortOption.ENDING_SOON;
    private Category currentCategory = Category.ALL;
    private String searchTerm = "";
    private List<AuctionListing> currentListings = new ArrayList<>();
    private int totalListings = 0;

    public AuctionBrowsePage() {

    }

    private void loadListings() {
        long start = System.nanoTime();
        DebugLogger.log("AuctionBrowse", "loadListings() START");

        DebugLogger.log("AuctionBrowse", "Getting AuctionDataManager...");
        AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
        DebugLogger.logTiming("AuctionBrowse", "Got AuctionDataManager", start);

        String categoryFilter = currentCategory == Category.ALL ? null : currentCategory.name();
        String search = searchTerm.isEmpty() ? null : searchTerm;
        DebugLogger.log("AuctionBrowse", "Filters: category=" + categoryFilter + ", search=" + search + ", sort=" + currentSort + ", page=" + currentPage);

        DebugLogger.log("AuctionBrowse", "Calling searchListings()...");
        long searchStart = System.nanoTime();
        currentListings = adm.searchListings(
                search,
                categoryFilter,
                currentSort.toDataSort(),
                currentPage,
                ITEMS_PER_PAGE
        );
        DebugLogger.logTiming("AuctionBrowse", "searchListings() returned " + currentListings.size() + " listings", searchStart);

        DebugLogger.log("AuctionBrowse", "Calling getListingCount()...");
        totalListings = adm.getListingCount(search, categoryFilter);
        DebugLogger.log("AuctionBrowse", "Total listings: " + totalListings);

        for (int i = 0; i < currentListings.size(); i++) {
            AuctionListing listing = currentListings.get(i);
            DebugLogger.log("AuctionBrowse", "Listing[" + i + "]: id=" + listing.getListingId() +
                ", itemId=" + listing.getItemId() + ", name=" + listing.getItemName());
        }

        DebugLogger.logTiming("AuctionBrowse", "loadListings() END", start);
    }

    private int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) totalListings / ITEMS_PER_PAGE));
    }

    private String buildHtml() {
        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .browse-container {
                        anchor-width: 850;
                        anchor-height: 620;
                    }
                    .filter-bar {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .category-dropdown {
                        anchor-width: 180;
                    }
                    .sort-dropdown {
                        anchor-width: 190;
                    }
                    .search-input {
                        flex-weight: 1;
                    }
                    .search-btn {
                        anchor-width: 100;
                    }
                    .listings-area {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .listing-btn {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .listing-icon {
                        anchor-width: 64;
                        anchor-height: 64;
                    }
                    .listing-info {
                        layout-mode: Top;
                        flex-weight: 1;
                    }
                    .listing-name {
                        font-size: 16;
                        font-weight: bold;
                        anchor-height: 24;
                    }
                    .listing-price {
                        color: #ffcc00;
                        font-size: 14;
                        anchor-height: 22;
                    }
                    .listing-count {
                        color: #aaaaaa;
                        font-size: 13;
                        anchor-height: 20;
                    }
                    .pagination-bar {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .page-btn {
                        anchor-width: 100;
                    }
                    .page-info {
                        flex-weight: 1;
                        text-align: center;
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .footer-bar {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .back-btn {
                        anchor-width: 120;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .refresh-btn {
                        anchor-width: 120;
                    }
                    .listing-spacer {
                        anchor-height: 6;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container browse-container" data-hyui-title="Auction House">
                        <div class="container-contents">

                            <!-- Filter Bar -->
                            <div class="filter-bar">
                                <select id="category-select" class="category-dropdown" value=\"""");
        html.append(currentCategory.name());
        html.append("""
                ">
                """);
        for (Category cat : Category.values()) {
            html.append("<option id=\"cat-").append(cat.name()).append("\" value=\"").append(cat.name()).append("\">")
                    .append(cat.label).append("</option>\n");
        }
        html.append("""
                                </select>
                                <select id="sort-select" class="sort-dropdown" value=\"""");
        html.append(currentSort.name());
        html.append("""
                ">
                """);
        for (SortOption sort : SortOption.values()) {
            html.append("<option id=\"sort-").append(sort.name()).append("\" value=\"").append(sort.name()).append("\">")
                    .append(sort.label).append("</option>\n");
        }
        html.append("""
                                </select>
                                <input id="search-input" type="text" value=\"""");
        html.append(escapeHtml(searchTerm));
        html.append("""
                "
                                       class="search-input" placeholder="Search items...">
                                <button id="btn-search">Search</button>
                            </div>

                            <!-- Listings Area -->
                            <div class="listings-area">
                """);

        for (int i = 0; i < currentListings.size(); i++) {
            AuctionListing listing = currentListings.get(i);
            html.append(buildListingRow(listing, i));
            if (i < currentListings.size() - 1) {
                html.append("<div id=\"spacer-").append(i).append("\" class=\"listing-spacer\"></div>\n");
            }
        }

        if (currentListings.isEmpty()) {
            html.append("""
                                <p id="empty-message" style="color: #888888; text-align: center;">No listings found.</p>
                    """);
        }

        html.append("""
                            </div>

                            <!-- Pagination Bar -->
                            <div class="pagination-bar">
                                <button id="btn-prev">Prev</button>
                                <p id="page-info" class="page-info">Page """);
        html.append(currentPage + 1).append(" of ").append(getTotalPages());
        html.append("""
                </p>
                                <button id="btn-next">Next</button>
                            </div>

                            <!-- Footer Bar -->
                            <div class="footer-bar">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
                                <button id="btn-refresh">Refresh</button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    private String buildListingRow(AuctionListing listing, int index) {
        long displayPrice = listing.isAllowBidding() && listing.getCurrentBid() > 0
                ? listing.getCurrentBid() : listing.getBuyNowPrice();

        String itemId = escapeHtml(listing.getItemId());
        DebugLogger.log("AuctionBrowse", "buildListingRow[" + index + "]: itemId=" + itemId + ", name=" + listing.getItemName());
        return """
                <button id="listing-%d" class="listing-btn">
                    <span id="icon-%d" class="item-icon listing-icon" data-hyui-item-id="%s"></span>
                    <div id="info-%d" class="listing-info">
                        <p id="name-%d" class="listing-name">%s</p>
                        <p id="price-%d" class="listing-price">%d coins</p>
                        <p id="count-%d" class="listing-count">x%d</p>
                    </div>
                </button>
                """.formatted(
                index,
                index, itemId,
                index,
                index, escapeHtml(listing.getItemName()),
                index, displayPrice,
                index, listing.getQuantity()
        );
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName, Player player) {
        long openStart = System.nanoTime();
        DebugLogger.logAlways("AuctionBrowse", "========== open() START for " + playerName + " ==========");
        DebugLogger.logThread("AuctionBrowse", "open() called");

        this.viewerUsername = username;
        this.viewerName = playerName;
        this.player = player;
        this.store = store;
        DebugLogger.log("AuctionBrowse", "Fields set: viewerUsername=" + username + ", store=" + store);

        DebugLogger.log("AuctionBrowse", "Calling loadListings()...");
        loadListings();
        DebugLogger.logTiming("AuctionBrowse", "loadListings() completed", openStart);

        DebugLogger.log("AuctionBrowse", "Calling buildHtml()...");
        long htmlStart = System.nanoTime();
        String html = buildHtml();
        DebugLogger.logTiming("AuctionBrowse", "buildHtml() completed, length=" + html.length(), htmlStart);
        DebugLogger.logHtml("AuctionBrowse", html);

        DebugLogger.log("AuctionBrowse", "Creating PageBuilder.pageForPlayer()...");
        long pageBuilderStart = System.nanoTime();
        page = PageBuilder.pageForPlayer(playerRef);
        DebugLogger.logTiming("AuctionBrowse", "PageBuilder created", pageBuilderStart);

        DebugLogger.log("AuctionBrowse", "Setting lifetime to CanDismiss...");
        page = page.withLifetime(CustomPageLifetime.CanDismiss);

        DebugLogger.log("AuctionBrowse", "Calling fromHtml()...");
        long fromHtmlStart = System.nanoTime();
        page = page.fromHtml(html);
        DebugLogger.logTiming("AuctionBrowse", "fromHtml() completed", fromHtmlStart);

        DebugLogger.log("AuctionBrowse", "Adding event listener: btn-back");
        page = page.addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: btn-back clicked");
                    new AuctionMainMenu().open(playerRef, store, viewerUsername, viewerName, player);
                });

        DebugLogger.log("AuctionBrowse", "Adding event listener: btn-prev");
        page = page.addEventListener("btn-prev", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: btn-prev clicked, currentPage=" + currentPage);
                    if (currentPage > 0) {
                        currentPage--;
                        open(playerRef, store, viewerUsername, viewerName, player);
                    }
                });

        DebugLogger.log("AuctionBrowse", "Adding event listener: btn-next");
        page = page.addEventListener("btn-next", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: btn-next clicked");
                    if (currentPage < getTotalPages() - 1) {
                        currentPage++;
                        open(playerRef, store, viewerUsername, viewerName, player);
                    }
                });

        DebugLogger.log("AuctionBrowse", "Adding event listener: btn-refresh");
        page = page.addEventListener("btn-refresh", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: btn-refresh clicked");
                    playerRef.sendMessage(Message.raw("Listings refreshed!"));
                    open(playerRef, store, viewerUsername, viewerName, player);
                });

        DebugLogger.log("AuctionBrowse", "Adding event listener: btn-search");
        page = page.addEventListener("btn-search", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: btn-search clicked");
                    ctx.getValue("search-input", String.class).ifPresent(search -> {
                        this.searchTerm = search.trim();
                        this.currentPage = 0;
                        open(playerRef, store, viewerUsername, viewerName, player);
                    });
                });

        DebugLogger.log("AuctionBrowse", "Adding event listener: category-select (ValueChanged)");
        page = page.addEventListener("category-select", CustomUIEventBindingType.ValueChanged, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: category-select ValueChanged");
                    ctx.getValue("category-select", String.class).ifPresent(value -> {
                        DebugLogger.log("AuctionBrowse", "category-select value=" + value + ", currentCategory=" + currentCategory);
                        try {
                            Category newCategory = Category.valueOf(value);

                            if (newCategory != currentCategory) {
                                DebugLogger.log("AuctionBrowse", "Category changed, reopening page");
                                currentCategory = newCategory;
                                currentPage = 0;
                                open(playerRef, store, viewerUsername, viewerName, player);
                            } else {
                                DebugLogger.log("AuctionBrowse", "Category unchanged, ignoring");
                            }
                        } catch (IllegalArgumentException e) {
                            DebugLogger.log("AuctionBrowse", "Invalid category value: " + value);
                        }
                    });
                });

        DebugLogger.log("AuctionBrowse", "Adding event listener: sort-select (ValueChanged)");
        page = page.addEventListener("sort-select", CustomUIEventBindingType.ValueChanged, (data, ctx) -> {
                    DebugLogger.log("AuctionBrowse", "EVENT: sort-select ValueChanged");
                    ctx.getValue("sort-select", String.class).ifPresent(value -> {
                        DebugLogger.log("AuctionBrowse", "sort-select value=" + value + ", currentSort=" + currentSort);
                        try {
                            SortOption newSort = SortOption.valueOf(value);

                            if (newSort != currentSort) {
                                DebugLogger.log("AuctionBrowse", "Sort changed, reopening page");
                                currentSort = newSort;
                                open(playerRef, store, viewerUsername, viewerName, player);
                            } else {
                                DebugLogger.log("AuctionBrowse", "Sort unchanged, ignoring");
                            }
                        } catch (IllegalArgumentException e) {
                            DebugLogger.log("AuctionBrowse", "Invalid sort value: " + value);
                        }
                    });
                });

        DebugLogger.logTiming("AuctionBrowse", "All standard event listeners added", openStart);

        DebugLogger.log("AuctionBrowse", "Adding " + currentListings.size() + " listing click handlers...");
        for (int i = 0; i < currentListings.size(); i++) {
            final AuctionListing listing = currentListings.get(i);
            final int listingIndex = i;
            DebugLogger.log("AuctionBrowse", "Adding event listener: listing-" + i + " (itemId=" + listing.getItemId() + ")");
            page = page.addEventListener("listing-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                DebugLogger.logAlways("AuctionBrowse", "EVENT: listing-" + listingIndex + " clicked, opening ListingDetailPage...");
                new ListingDetailPage(listing, viewerUsername).open(playerRef, store, viewerUsername, viewerName, player);
            });
        }
        DebugLogger.log("AuctionBrowse", "All listing click handlers added");

        DebugLogger.logTiming("AuctionBrowse", "All event listeners registered, ready to open page", openStart);
        DebugLogger.logAlways("AuctionBrowse", "Calling page.open(store)...");

        long pageOpenStart = System.nanoTime();
        page.open(store);

        DebugLogger.logTiming("AuctionBrowse", "page.open(store) returned", pageOpenStart);
        DebugLogger.logAlways("AuctionBrowse", "========== open() END for " + playerName + " ==========");
    }
}
