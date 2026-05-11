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
import org.hytalehq.economy.data.RankDataManager;
import org.hytalehq.economy.data.StoreRank;
import org.hytalehq.economy.util.ConsoleCommandHelper;
import org.hytalehq.economy.util.PrefixHelper;

import java.text.NumberFormat;
import java.util.Locale;

public class StoreRankConfirmDialog {

    private final StoreRank rank;
    private PageBuilder page;

    public StoreRankConfirmDialog(StoreRank rank) {
        this.rank = rank;
    }

    private String buildHtml(String username) {
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);
        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";
        boolean canAfford = gemBalance >= rank.getGemPrice();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .confirm-container {
                        anchor-width: 520;
                        anchor-height: 400;
                    }
                    .rank-display {
                        layout-mode: TopScrolling;
                        anchor-height: 100;
                    }
                    .rank-title {
                        font-weight: bold;
                        font-size: 22;
                        color: #ffcc00;
                    }
                    .rank-description {
                        font-size: 15;
                        color: #aaaaaa;
                    }
                    .info-spacer {
                        anchor-height: 14;
                    }
                    .price-section {
                        layout-mode: Left;
                        anchor-height: 45;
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
                        anchor-height: 45;
                        background-color: #1a1a2e 3;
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
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .btn-spacer {
                        anchor-width: 10;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container confirm-container" data-hyui-title="Confirm Purchase">
                        <div class="container-contents">

                            <div class="rank-display">
                                <p class="rank-title">""");
        html.append(escapeHtml(rank.getName()));
        html.append("""
                </p>
                                <p class="rank-description">""");
        html.append(escapeHtml(rank.getDescription()));
        html.append("""
                </p>
                            </div>

                            <div class="info-spacer"></div>

                            <div class="price-section">
                                <p class="price-label">Cost:</p>
                                <p class="price-value">""");
        html.append(formatNumber(rank.getGemPrice())).append(" ").append(escapeHtml(gemName));
        html.append("""
                </p>
                            </div>

                            <div class="balance-section">
                                <p class="balance-label">Your """);
        html.append(escapeHtml(gemName));
        html.append("""
                :</p>
                                <p class="balance-value """);
        html.append(canAfford ? "balance-ok" : "balance-low");
        html.append("""
                ">""");
        html.append(formatNumber(gemBalance));
        html.append("""
                </p>
                            </div>

                            <div class="info-spacer"></div>

                            <div class="footer-section">
                                <button id="btn-cancel">Cancel</button>
                                <div class="spacer"></div>
                                <button id="btn-confirm">Confirm Purchase</button>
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
                .addEventListener("btn-cancel", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreRanksPage().open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-confirm", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    processPurchase(playerRef, store, username, playerName);
                });

        page.open(store);
    }

    private void processPurchase(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";

        String currentRank = RankDataManager.getInstance().getRank(username);
        if (!rank.getRequiredRank().equalsIgnoreCase(currentRank)) {
            playerRef.sendMessage(Message.raw("You don't meet the requirements for this rank."));
            new StoreRanksPage().open(playerRef, store, username, playerName);
            return;
        }

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (!gpdm.hasPremiumBalance(username, rank.getGemPrice())) {
            playerRef.sendMessage(Message.raw("Insufficient " + gemName + "! You need " + formatNumber(rank.getGemPrice()) + " " + gemName + "."));
            return;
        }

        if (!gpdm.removePremiumBalance(username, rank.getGemPrice())) {
            playerRef.sendMessage(Message.raw("Transaction failed. Please try again."));
            return;
        }

        RankDataManager.getInstance().setRank(username, rank.getId());

        ConsoleCommandHelper.executeCommands(rank.getCommands(), username);

        PrefixHelper.applyPrefix(username);

        playerRef.sendMessage(Message.raw("Congratulations! You are now " + rank.getName() + "!"));

        new StoreRanksPage().open(playerRef, store, username, playerName);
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
