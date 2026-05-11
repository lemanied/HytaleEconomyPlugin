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
import org.hytalehq.economy.data.ShopDataManager;
import org.hytalehq.economy.util.InventoryHelper;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ShopSellPage {

    private static final int ITEMS_PER_PAGE = 5;

    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private long playerBalance;
    private String currencySymbol;
    private Map<String, Long> sellPrices;
    private List<SellableItem> sellableItems = new ArrayList<>();
    private int selectedIndex = -1;
    private int sellQuantity = 1;
    private int currentPage = 0;
    private PlayerDataManager playerManager;

    private static class SellableItem {
        final String itemId;
        final int quantity;
        final int slot;
        final String section;
        final long sellPrice;

        SellableItem(InventoryHelper.InventoryItem invItem, long sellPrice) {
            this.itemId = invItem.itemId;
            this.quantity = invItem.quantity;
            this.slot = invItem.slot;
            this.section = invItem.section;
            this.sellPrice = sellPrice;
        }

        String getDisplayName() {
            if (itemId == null) return "Unknown Item";
            String name = itemId;
            if (name.contains("_")) {
                String[] parts = name.split("_");
                if (parts.length >= 2) {
                    name = parts[parts.length - 1];
                }
            }
            name = name.replaceAll("([a-z])([A-Z])", "$1 $2");
            return name;
        }
    }

    public ShopSellPage() {
        CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
        this.currencySymbol = currency != null ? currency.symbol : "◎";
        this.sellPrices = ShopDataManager.getInstance().getSellableItems();
    }

    private void loadSellableItems(Player player) {
        sellableItems.clear();
        List<InventoryHelper.InventoryItem> inventoryItems = InventoryHelper.getInventoryItems(player);

        for (InventoryHelper.InventoryItem invItem : inventoryItems) {
            Long price = sellPrices.get(invItem.itemId);
            if (price != null && price > 0) {
                sellableItems.add(new SellableItem(invItem, price));
            }
        }
    }

    private int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) sellableItems.size() / ITEMS_PER_PAGE));
    }

    private List<SellableItem> getPageItems() {
        int start = currentPage * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, sellableItems.size());
        if (start >= sellableItems.size()) {
            return new ArrayList<>();
        }
        return sellableItems.subList(start, end);
    }

    private String buildHtml() {
        List<SellableItem> pageItems = getPageItems();
        SellableItem selectedItem = selectedIndex >= 0 && selectedIndex < sellableItems.size()
                ? sellableItems.get(selectedIndex) : null;

        long totalValue = 0;
        if (selectedItem != null) {
            totalValue = selectedItem.sellPrice * Math.min(sellQuantity, selectedItem.quantity);
        }

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .sell-container {
                        anchor-width: 1050;
                        anchor-height: 680;
                    }
                    .balance-section {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .balance-label {
                        color: #aaaaaa;
                        font-size: 14;
                        layout-mode: Left;
                        flex-weight: 1;
                    }
                    .balance-value {
                        color: #ffcc00;
                        font-weight: bold;
                        font-size: 16;
                        layout-mode: Left;
                    }
                    .items-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-row {
                        layout-mode: Left;
                        anchor-height: 65;
                    }
                    .item-row-selected {
                        layout-mode: Left;
                        anchor-height: 65;
                    }
                    .item-icon-area {
                        anchor-width: 65;
                    }
                    .item-icon {
                        anchor-width: 48;
                        anchor-height: 48;
                    }
                    .item-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .item-name {
                        font-weight: bold;
                        font-size: 14;
                    }
                    .item-details {
                        color: #888888;
                        font-size: 12;
                    }
                    .item-price {
                        color: #88ff88;
                        font-size: 14;
                        anchor-width: 140;
                        layout-mode: Left;
                    }
                    .select-btn {
                        anchor-width: 160;
                        anchor-height: 45;
                    }
                    .item-spacer {
                        anchor-height: 6;
                    }
                    .pagination-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .page-btn {
                        anchor-width: 140;
                        anchor-height: 40;
                    }
                    .page-info {
                        flex-weight: 1;
                        layout-mode: Left;
                        color: #888888;
                        font-size: 14;
                    }
                    .selection-section {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .selected-preview {
                        anchor-width: 80;
                    }
                    .selected-icon {
                        anchor-width: 56;
                        anchor-height: 56;
                    }
                    .selected-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .selected-name {
                        font-weight: bold;
                        font-size: 16;
                    }
                    .selected-value {
                        color: #88ff88;
                        font-size: 18;
                        font-weight: bold;
                    }
                    .quantity-controls {
                        layout-mode: Left;
                        anchor-width: 420;
                    }
                    .qty-btn {
                        flex-weight: 1;
                        anchor-height: 40;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .back-btn {
                        anchor-width: 150;
                        anchor-height: 40;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .refresh-btn {
                        anchor-width: 160;
                        anchor-height: 40;
                    }
                    .sell-btn {
                        anchor-width: 150;
                        anchor-height: 40;
                    }
                    .empty-message {
                        color: #888888;
                        layout-mode: Left;
                        font-size: 14;
                    }
                    .no-selection {
                        color: #888888;
                        layout-mode: Left;
                        font-size: 14;
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container sell-container" data-hyui-title="Sell Items">
                        <div class="container-contents">

                            <!-- Balance Display -->
                            <div class="balance-section">
                                <p class="balance-label">Balance:</p>
                                <p class="balance-value">""");
        html.append(currencySymbol).append(formatBalance(playerBalance));
        html.append("""
                </p>
                            </div>

                            <!-- Items List -->
                            <div class="items-section">
                """);

        if (sellableItems.isEmpty()) {
            html.append("""
                                <p class="empty-message">No sellable items in your inventory.</p>
                                <p class="empty-message">Only items with shop sell prices can be sold here.</p>
                    """);
        } else {
            int startIndex = currentPage * ITEMS_PER_PAGE;
            for (int i = 0; i < pageItems.size(); i++) {
                SellableItem item = pageItems.get(i);
                int globalIndex = startIndex + i;
                boolean isSelected = (globalIndex == selectedIndex);
                html.append(buildItemRow(item, globalIndex, isSelected));
                if (i < pageItems.size() - 1) {
                    html.append("<div class=\"item-spacer\"></div>\n");
                }
            }
        }

        html.append("""
                            </div>

                            <!-- Pagination -->
                            <div class="pagination-section">
                                <button id="btn-prev" class="page-btn">Prev</button>
                """);
        html.append("<p class=\"page-info\">Page ").append(currentPage + 1)
                .append(" of ").append(getTotalPages()).append("</p>");
        html.append("""
                                <button id="btn-next" class="page-btn">Next</button>
                            </div>

                            <!-- Selection Preview -->
                            <div class="selection-section">
                """);

        if (selectedItem != null) {
            int maxQty = selectedItem.quantity;
            int displayQty = Math.min(sellQuantity, maxQty);
            html.append("""
                                <div class="selected-preview">
                                    <span class="selected-icon" data-hyui-item-id=\"""");
            html.append(selectedItem.itemId);
            html.append("""
                \"></span>
                                </div>
                                <div class="selected-info">
                                    <p class="selected-name">""");
            html.append(selectedItem.getDisplayName());
            html.append(" x").append(displayQty);
            html.append("""
                </p>
                                    <p class="selected-value">""");
            html.append(currencySymbol).append(formatBalance(totalValue));
            html.append("""
                </p>
                                </div>
                                <div class="quantity-controls">
                                    <button id="btn-qty-1" class="qty-btn">x1</button>
                                    <button id="btn-qty-half" class="qty-btn">Half</button>
                                    <button id="btn-qty-all" class="qty-btn">All</button>
                                </div>
                    """);
        } else {
            html.append("""
                                <p class="no-selection">Select an item to sell</p>
                    """);
        }

        html.append("""
                            </div>

                            <!-- Footer -->
                            <div class="footer-section">
                                <button id="btn-back" class="back-btn">Back</button>
                                <div class="spacer"></div>
                                <button id="btn-refresh" class="refresh-btn">Refresh</button>
                                <button id="btn-sell" class="sell-btn">Sell</button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    private String buildItemRow(SellableItem item, int index, boolean isSelected) {
        String rowClass = isSelected ? "item-row-selected" : "item-row";
        return """
                <div class="%s">
                    <div class="item-icon-area">
                        <span class="item-icon" data-hyui-item-id="%s"></span>
                    </div>
                    <div class="item-info">
                        <p class="item-name">%s</p>
                        <p class="item-details">x%d in %s</p>
                    </div>
                    <p class="item-price">%s%s ea.</p>
                    <button id="item-%d" class="select-btn">Select</button>
                </div>
                """.formatted(
                rowClass,
                item.itemId,
                item.getDisplayName(),
                item.quantity,
                item.section,
                currencySymbol,
                formatBalance(item.sellPrice),
                index
        );
    }

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;

        this.playerManager = EconomyPlugin.getInstance().getPlayerManager(store);
        this.playerBalance = playerManager.getBalance(playerUuid);

        loadSellableItems(player);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopMainMenu().open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-refresh", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    selectedIndex = -1;
                    sellQuantity = 1;
                    loadSellableItems(player);
                    open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-prev", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    if (currentPage > 0) {
                        currentPage--;
                        open(playerRef, store, playerUuid, playerName, player);
                    }
                })
                .addEventListener("btn-next", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    if (currentPage < getTotalPages() - 1) {
                        currentPage++;
                        open(playerRef, store, playerUuid, playerName, player);
                    }
                })
                .addEventListener("btn-sell", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    if (selectedIndex < 0 || selectedIndex >= sellableItems.size()) {
                        playerRef.sendMessage(Message.raw("Select an item to sell."));
                        return;
                    }

                    SellableItem item = sellableItems.get(selectedIndex);
                    int actualQuantity = Math.min(sellQuantity, item.quantity);
                    long totalValue = item.sellPrice * actualQuantity;

                    boolean removed;
                    if ("backpack".equals(item.section)) {
                        removed = InventoryHelper.removeItemFromBackpackSlot(
                                player,
                                item.slot,
                                item.itemId,
                                actualQuantity
                        );
                    } else {
                        removed = InventoryHelper.removeItemFromSlot(
                                player,
                                item.slot,
                                item.itemId,
                                actualQuantity
                        );
                    }

                    if (removed) {

                        playerManager.addBalance(playerUuid, playerName, totalValue);
                        playerRef.sendMessage(Message.raw("Sold " + actualQuantity + "x " + item.getDisplayName() +
                                " for " + currencySymbol + formatBalance(totalValue)));

                        selectedIndex = -1;
                        sellQuantity = 1;
                        loadSellableItems(player);
                        this.playerBalance = playerManager.getBalance(playerUuid);
                        open(playerRef, store, playerUuid, playerName, player);
                    } else {
                        playerRef.sendMessage(Message.raw("Failed to sell item. Try refreshing."));
                    }
                });

        if (selectedIndex >= 0 && selectedIndex < sellableItems.size()) {
            page = page.addEventListener("btn-qty-1", CustomUIEventBindingType.Activating, (data, ctx) -> {
                        sellQuantity = 1;
                        open(playerRef, store, playerUuid, playerName, player);
                    })
                    .addEventListener("btn-qty-half", CustomUIEventBindingType.Activating, (data, ctx) -> {
                        if (selectedIndex >= 0 && selectedIndex < sellableItems.size()) {
                            sellQuantity = Math.max(1, sellableItems.get(selectedIndex).quantity / 2);
                            open(playerRef, store, playerUuid, playerName, player);
                        }
                    })
                    .addEventListener("btn-qty-all", CustomUIEventBindingType.Activating, (data, ctx) -> {
                        if (selectedIndex >= 0 && selectedIndex < sellableItems.size()) {
                            sellQuantity = sellableItems.get(selectedIndex).quantity;
                            open(playerRef, store, playerUuid, playerName, player);
                        }
                    });
        }

        List<SellableItem> pageItems = getPageItems();
        int startIndex = currentPage * ITEMS_PER_PAGE;
        for (int i = 0; i < pageItems.size(); i++) {
            final int globalIndex = startIndex + i;
            page = page.addEventListener("item-" + globalIndex, CustomUIEventBindingType.Activating, (data, ctx) -> {
                selectedIndex = globalIndex;
                sellQuantity = 1;
                open(playerRef, store, playerUuid, playerName, player);
            });
        }

        page.open(store);
    }
}
