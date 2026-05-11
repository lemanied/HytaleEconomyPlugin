package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.ShopData;
import org.hytalehq.economy.data.ShopDataManager;

import java.util.List;
import java.util.UUID;

public class ShopMainMenu {

    private static final int ITEMS_PER_ROW = 7;

    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private Player player;
    private Store<EntityStore> store;
    private List<ShopData.ShopCategory> categories;
    private int selectedCategoryIndex = 0;

    public ShopMainMenu() {
        this.categories = ShopDataManager.getInstance().getCategories();
    }

    private String buildHtml() {
        ShopData.ShopCategory selectedCategory = categories.isEmpty() ? null : categories.get(selectedCategoryIndex);
        List<ShopData.ShopItem> items = selectedCategory != null && selectedCategory.getItems() != null
                ? selectedCategory.getItems() : List.of();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .shop-container {
                        anchor-width: 1100;
                        anchor-height: 700;
                    }
                    .tab-row {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .tab-btn {
                        flex-weight: 1;
                    }
                    .tab-btn-active {
                        flex-weight: 1;
                    }
                    .items-grid {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .grid-row {
                        layout-mode: Left;
                        anchor-height: 130;
                    }
                    .item-btn {
                        anchor-width: 145;
                        anchor-height: 120;
                    }
                    .item-icon {
                        anchor-width: 56;
                        anchor-height: 56;
                        anchor-top: 8;
                        anchor-left: 44;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 12;
                        anchor-top: 68;
                        anchor-left: 0;
                        anchor-width: 145;
                        horizontal-align: center;
                    }
                    .item-prices {
                        color: #aaaaaa;
                        font-size: 11;
                        anchor-top: 88;
                        anchor-left: 0;
                        anchor-width: 145;
                        horizontal-align: center;
                    }
                    .empty-cell {
                        anchor-width: 145;
                        anchor-height: 120;
                    }
                    .footer-row {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container shop-container" data-hyui-title="HytaleHQ - Shop">
                        <div class="container-contents">

                            <!-- Category Tabs -->
                            <div class="tab-row">
                """);

        for (int i = 0; i < categories.size(); i++) {
            ShopData.ShopCategory cat = categories.get(i);
            boolean isActive = (i == selectedCategoryIndex);

            String btnClass = isActive ? "secondary-button tab-btn-active" : "tertiary-button tab-btn";
            html.append("<button id=\"tab-").append(i)
                .append("\" class=\"").append(btnClass).append("\">")
                .append(escapeHtml(cat.getName()))
                .append("</button>\n");
        }

        html.append("""
                            </div>

                            <!-- Items Grid -->
                            <div class="items-grid">
                """);

        if (items.isEmpty()) {
            html.append("<p style=\"color: #888888; text-align: center; anchor-height: 50;\">No items in this category.</p>\n");
        } else {
            int rowCount = (items.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
            for (int row = 0; row < rowCount; row++) {
                html.append("<div class=\"grid-row\">\n");
                for (int col = 0; col < ITEMS_PER_ROW; col++) {
                    int itemIndex = row * ITEMS_PER_ROW + col;
                    if (itemIndex < items.size()) {
                        ShopData.ShopItem item = items.get(itemIndex);
                        html.append(buildItemCell(item, itemIndex));
                    } else {

                        html.append("<div class=\"empty-cell\"></div>\n");
                    }
                }
                html.append("</div>\n");
            }
        }

        html.append("""
                            </div>

                            <!-- Footer -->
                            <div class="footer-row">
                                <button id="btn-close">Close</button>
                                <div class="spacer"></div>
                                <button id="btn-sell">Sell Items</button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    private String buildItemCell(ShopData.ShopItem item, int index) {
        String priceText = formatPrices(item.getBuyPrice(), item.getSellPrice());
        String displayName = truncateName(item.getDisplayName(), 14);
        String itemId = item.getItemId();

        return """
                <button id="item-%d" class="item-btn">
                    <span id="icon-%d" class="item-icon" data-hyui-item-id="%s"></span>
                    <p id="name-%d" class="item-name">%s</p>
                    <p id="price-%d" class="item-prices">%s</p>
                </button>
                """.formatted(
                index,
                index, escapeHtml(itemId),
                index, escapeHtml(displayName),
                index, priceText
        );
    }

    private String formatPrices(long buyPrice, long sellPrice) {
        String buyStr = buyPrice > 0 ? formatCompactPrice(buyPrice) : "-";
        String sellStr = sellPrice > 0 ? formatCompactPrice(sellPrice) : "-";
        return "B: " + buyStr + " / S: " + sellStr;
    }

    private String formatCompactPrice(long price) {
        if (price >= 1000000) {
            return (price / 1000000) + "M";
        } else if (price >= 1000) {
            return (price / 1000) + "k";
        }
        return String.valueOf(price);
    }

    private String truncateName(String name, int maxLength) {
        if (name == null) return "";
        if (name.length() <= maxLength) return name;
        return name.substring(0, maxLength - 2) + "..";
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.player = player;
        this.store = store;

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-close", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    ctx.getPage().ifPresent(p -> p.close());
                })
                .addEventListener("btn-sell", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopSellPage().open(playerRef, store, playerUuid, playerName, player);
                });

        for (int i = 0; i < categories.size(); i++) {
            final int categoryIndex = i;
            page = page.addEventListener("tab-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                if (categoryIndex != selectedCategoryIndex) {
                    selectedCategoryIndex = categoryIndex;

                    open(playerRef, store, playerUuid, playerName, player);
                }
            });
        }

        ShopData.ShopCategory selectedCategory = categories.isEmpty() ? null : categories.get(selectedCategoryIndex);
        List<ShopData.ShopItem> items = selectedCategory != null && selectedCategory.getItems() != null
                ? selectedCategory.getItems() : List.of();

        for (int i = 0; i < items.size(); i++) {
            final ShopData.ShopItem item = items.get(i);
            page = page.addEventListener("item-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                openBuyDialog(playerRef, store, item, player);
            });
        }

        page.open(store);
    }

    private void openBuyDialog(PlayerRef playerRef, Store<EntityStore> store, ShopData.ShopItem item, Player player) {
        new ShopBuyDialog(item, selectedCategoryIndex).open(playerRef, store, playerUuid, playerName, player);
    }
}
