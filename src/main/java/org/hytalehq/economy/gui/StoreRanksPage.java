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
import org.hytalehq.economy.data.RankDataManager;
import org.hytalehq.economy.data.StoreRank;
import org.hytalehq.economy.data.StoreRanksManager;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class StoreRanksPage {

    private PageBuilder page;

    public StoreRanksPage() {}

    private String buildHtml(String username) {
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);
        String currentRank = RankDataManager.getInstance().getRank(username);
        int playerTier = StoreRanksManager.getInstance().getPlayerTier(username);
        List<StoreRank> allRanks = StoreRanksManager.getInstance().getAllRanksSorted();

        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .ranks-container {
                        anchor-width: 680;
                        anchor-height: 560;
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
                    .current-rank {
                        color: #ffcc00;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .section-spacer {
                        anchor-height: 10;
                    }
                    .ranks-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .rank-row {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .rank-row-available {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .rank-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .rank-name {
                        font-weight: bold;
                        font-size: 18;
                        color: #ffffff;
                    }
                    .rank-desc {
                        font-size: 14;
                        color: #aaaaaa;
                    }
                    .rank-price {
                        font-size: 14;
                        color: #00ccff;
                    }
                    .rank-status {
                        anchor-width: 130;
                        font-size: 14;
                        font-weight: bold;
                    }
                    .status-owned {
                        color: #44ff44;
                    }
                    .status-available {
                        color: #ffcc00;
                    }
                    .status-locked {
                        color: #666666;
                    }
                    .rank-spacer {
                        anchor-height: 8;
                    }
                    .rank-buy-btn {
                        anchor-width: 130;
                        anchor-height: 45;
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
                    <div class="decorated-container ranks-container" data-hyui-title="Ranks">
                        <div class="container-contents">

                            <div class="header-section">
                                <p class="header-label">Current Rank:</p>
                                <p class="current-rank">""");
        html.append(escapeHtml(formatRankDisplay(currentRank)));
        html.append("""
                </p>
                                <p class="header-label">""");
        html.append(escapeHtml(gemName)).append(":");
        html.append("""
                </p>
                                <p class="header-value">""");
        html.append(formatNumber(gemBalance));
        html.append("""
                </p>
                            </div>

                            <div class="section-spacer"></div>

                            <div class="ranks-list">
                """);

        for (int i = 0; i < allRanks.size(); i++) {
            StoreRank rank = allRanks.get(i);
            boolean isOwned = rank.getTier() <= playerTier;
            boolean isAvailable = !isOwned && rank.getRequiredRank().equalsIgnoreCase(currentRank);

            String rowClass = isAvailable ? "rank-row-available" : "rank-row";
            html.append("<div class=\"").append(rowClass).append("\">");

            html.append("<div class=\"rank-info\">");
            html.append("<p class=\"rank-name\">").append(escapeHtml(rank.getName())).append("</p>");
            html.append("<p class=\"rank-desc\">").append(escapeHtml(rank.getDescription())).append("</p>");
            html.append("<p class=\"rank-price\">").append(formatNumber(rank.getGemPrice())).append(" ").append(escapeHtml(gemName)).append("</p>");
            html.append("</div>");

            if (isOwned) {
                html.append("<p class=\"rank-status status-owned\">[OWNED]</p>");
            } else if (isAvailable) {
                html.append("<button id=\"rank-buy-").append(i).append("\" class=\"rank-buy-btn\">Purchase</button>");
            } else {
                html.append("<p class=\"rank-status status-locked\">[LOCKED]</p>");
            }

            html.append("</div>");
            html.append("<div class=\"rank-spacer\"></div>");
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
        String currentRank = RankDataManager.getInstance().getRank(username);
        List<StoreRank> allRanks = StoreRanksManager.getInstance().getAllRanksSorted();
        int playerTier = StoreRanksManager.getInstance().getPlayerTier(username);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml(username))
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreMainMenu().open(playerRef, store, username, playerName);
                });

        for (int i = 0; i < allRanks.size(); i++) {
            StoreRank rank = allRanks.get(i);
            boolean isOwned = rank.getTier() <= playerTier;
            boolean isAvailable = !isOwned && rank.getRequiredRank().equalsIgnoreCase(currentRank);

            if (isAvailable) {
                final StoreRank availableRank = rank;
                page = page.addEventListener("rank-buy-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreRankConfirmDialog(availableRank).open(playerRef, store, username, playerName);
                });
            }
        }

        page.open(store);
    }

    private String formatRankDisplay(String rank) {
        if (rank == null || rank.isEmpty() || "default".equalsIgnoreCase(rank)) {
            return "Default";
        }

        return rank.substring(0, 1).toUpperCase() + rank.substring(1);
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
