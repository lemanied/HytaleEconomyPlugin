package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.PremiumCurrencyConfig;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.LootcrateKey;
import org.hytalehq.economy.data.LootcratesManager;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class StoreLootcratesPage {

    private PageBuilder page;

    public StoreLootcratesPage() {}

    private String buildHtml(String username) {
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);
        List<LootcrateKey> keys = LootcratesManager.getInstance().getAllKeys();

        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .crates-container {
                        anchor-width: 680;
                        anchor-height: 540;
                    }
                    .header-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .header-label {
                        flex-weight: 1;
                        color: #aaaaaa;
                        font-size: 15;
                    }
                    .header-value {
                        color: #00ccff;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .section-spacer {
                        anchor-height: 10;
                    }
                    .keys-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .key-row {
                        layout-mode: Left;
                        anchor-height: 75;
                    }
                    .key-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .key-name {
                        font-weight: bold;
                        font-size: 18;
                        color: #ffffff;
                    }
                    .key-desc {
                        font-size: 14;
                        color: #aaaaaa;
                    }
                    .key-price {
                        anchor-width: 150;
                        color: #00ccff;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .key-buy-btn {
                        anchor-width: 110;
                        anchor-height: 45;
                    }
                    .key-spacer {
                        anchor-height: 8;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container crates-container" data-hyui-title="Lootcrate Keys">
                        <div class="container-contents">

                            <div class="header-section">
                                <p class="header-label">Your """);
        html.append(escapeHtml(gemName));
        html.append("""
                :</p>
                                <p class="header-value">""");
        html.append(formatNumber(gemBalance));
        html.append("""
                </p>
                            </div>

                            <div class="section-spacer"></div>

                            <div class="keys-list">
                """);

        for (int i = 0; i < keys.size(); i++) {
            LootcrateKey key = keys.get(i);
            html.append("<div class=\"key-row\">");

            html.append("<div class=\"key-info\">");
            html.append("<p class=\"key-name\">").append(escapeHtml(key.getName())).append("</p>");
            html.append("<p class=\"key-desc\">").append(escapeHtml(key.getDescription())).append("</p>");
            html.append("</div>");

            html.append("<p class=\"key-price\">").append(formatNumber(key.getGemPrice())).append(" ").append(escapeHtml(gemName)).append("</p>");

            html.append("<button id=\"key-").append(i).append("\" class=\"key-buy-btn\">Buy</button>");

            html.append("</div>");
            html.append("<div class=\"key-spacer\"></div>");
        }

        html.append("""
                            </div>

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
        List<LootcrateKey> keys = LootcratesManager.getInstance().getAllKeys();

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml(username))
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreMainMenu().open(playerRef, store, username, playerName);
                });

        for (int i = 0; i < keys.size(); i++) {
            final LootcrateKey key = keys.get(i);
            page = page.addEventListener("key-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                new StoreLootcrateConfirmDialog(key).open(playerRef, store, username, playerName);
            });
        }

        page.open(store);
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
