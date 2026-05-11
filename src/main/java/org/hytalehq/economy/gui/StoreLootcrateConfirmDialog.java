package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.PremiumCurrencyConfig;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.LootcrateKey;
import org.hytalehq.economy.util.ConsoleCommandHelper;

import java.text.NumberFormat;
import java.util.Locale;

public class StoreLootcrateConfirmDialog {

    private static final int[] QUANTITIES = {1, 2, 3, 5, 10};

    private final LootcrateKey key;
    private PageBuilder page;

    public StoreLootcrateConfirmDialog(LootcrateKey key) {
        this.key = key;
    }

    private String buildHtml(String username) {
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);
        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .buy-dialog {
                        anchor-width: 580;
                        anchor-height: 500;
                    }
                    .key-display {
                        layout-mode: TopScrolling;
                        anchor-height: 90;
                    }
                    .key-title {
                        font-weight: bold;
                        font-size: 20;
                        color: #ffffff;
                    }
                    .key-description {
                        font-size: 15;
                        color: #aaaaaa;
                    }
                    .info-spacer {
                        anchor-height: 12;
                    }
                    .price-section {
                        layout-mode: Left;
                        anchor-height: 40;
                    }
                    .price-label {
                        flex-weight: 1;
                        color: #aaaaaa;
                        font-size: 16;
                    }
                    .price-value {
                        color: #00ccff;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .balance-section {
                        layout-mode: Left;
                        anchor-height: 40;
                    }
                    .balance-label {
                        flex-weight: 1;
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .balance-value {
                        font-weight: bold;
                        font-size: 14;
                    }
                    .balance-ok {
                        color: #44ff44;
                    }
                    .balance-low {
                        color: #ff4444;
                    }
                    .qty-buttons {
                        layout-mode: TopScrolling;
                        anchor-height: 130;
                    }
                    .qty-row {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .qty-label {
                        anchor-width: 70;
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .qty-btn {
                        flex-weight: 1;
                        anchor-height: 45;
                    }
                    .btn-spacer {
                        anchor-width: 10;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container buy-dialog" data-hyui-title="Buy Keys">
                        <div class="container-contents">

                            <div class="key-display">
                                <p class="key-title">""");
        html.append(escapeHtml(key.getName()));
        html.append("""
                </p>
                                <p class="key-description">""");
        html.append(escapeHtml(key.getDescription()));
        html.append("""
                </p>
                            </div>

                            <div class="info-spacer"></div>

                            <div class="price-section">
                                <p class="price-label">Price per key:</p>
                                <p class="price-value">""");
        html.append(formatNumber(key.getGemPrice())).append(" ").append(escapeHtml(gemName));
        html.append("""
                </p>
                            </div>

                            <div class="balance-section">
                                <p class="balance-label">Your """);
        html.append(escapeHtml(gemName));
        html.append("""
                :</p>
                                <p class="balance-value """);
        html.append(gemBalance >= key.getGemPrice() ? "balance-ok" : "balance-low");
        html.append("""
                ">""");
        html.append(formatNumber(gemBalance));
        html.append("""
                </p>
                            </div>

                            <div class="info-spacer"></div>

                            <div class="qty-buttons">
                                <div class="qty-row">
                                    <p class="qty-label">Buy:</p>
                """);

        int[] row1 = {1, 2, 3};
        for (int i = 0; i < row1.length; i++) {
            int qty = row1[i];
            long totalCost = key.getGemPrice() * qty;
            if (i > 0) {
                html.append("<div class=\"btn-spacer\"></div>");
            }
            html.append("<button id=\"buy-").append(qty).append("\" class=\"qty-btn\">");
            html.append(qty).append("x (").append(formatNumber(totalCost)).append(")");
            html.append("</button>");
        }

        html.append("""
                                </div>
                                <div class="qty-row">
                                    <p class="qty-label"></p>
                """);

        int[] row2 = {5, 10};
        for (int i = 0; i < row2.length; i++) {
            int qty = row2[i];
            long totalCost = key.getGemPrice() * qty;
            if (i > 0) {
                html.append("<div class=\"btn-spacer\"></div>");
            }
            html.append("<button id=\"buy-").append(qty).append("\" class=\"qty-btn\">");
            html.append(qty).append("x (").append(formatNumber(totalCost)).append(")");
            html.append("</button>");
        }

        html.append("""
                                </div>
                            </div>

                            <div class="info-spacer"></div>

                            <div class="footer-section">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml(username))
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreLootcratesPage().open(playerRef, store, username, playerName);
                });

        for (int qty : QUANTITIES) {
            page = page.addEventListener("buy-" + qty, CustomUIEventBindingType.Activating, (data, ctx) -> {
                processPurchase(playerRef, store, username, playerName, qty);
            });
        }

        page.open(store);
    }

    private void processPurchase(PlayerRef playerRef, Store<EntityStore> store,
                                 String username, String playerName, int quantity) {
        long totalCost = key.getGemPrice() * quantity;

        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();

        if (!gpdm.hasPremiumBalance(username, totalCost)) {
            playerRef.sendMessage(Message.raw("Insufficient " + gemName + "! You need " + formatNumber(totalCost) + " " + gemName + "."));
            return;
        }

        if (!gpdm.removePremiumBalance(username, totalCost)) {
            playerRef.sendMessage(Message.raw("Transaction failed. Please try again."));
            return;
        }

        ConsoleCommandHelper.executeCommands(key.getCommands(), username, quantity);

        playerRef.sendMessage(Message.raw("Purchased " + quantity + "x " + key.getName() + " for " + formatNumber(totalCost) + " " + gemName + "!"));

        new StoreLootcrateConfirmDialog(key).open(playerRef, store, username, playerName);
    }

    private String formatNumber(long value) {
        return NumberFormat.getNumberInstance(Locale.US).format(value);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
