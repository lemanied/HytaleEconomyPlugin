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

import java.text.NumberFormat;
import java.util.Locale;

public class StoreMainMenu {

    private PageBuilder page;

    public StoreMainMenu() {}

    private String buildHtml(String username) {
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);
        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";

        return """
                <style>
                    .menu-container {
                        anchor-width: 520;
                        anchor-height: 450;
                    }
                    .balance-row {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .balance-label {
                        flex-weight: 1;
                        color: #aaaaaa;
                        font-size: 15;
                    }
                    .balance-value {
                        color: #00ccff;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .menu-spacer {
                        anchor-height: 14;
                    }
                    .button-spacer {
                        anchor-height: 16;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container menu-container" data-hyui-title="Premium Store">
                        <div class="container-contents">

                            <div class="balance-row">
                                <p class="balance-label">Your """ + escapeHtml(gemName) + """
                :</p>
                                <p class="balance-value">""" + formatNumber(gemBalance) + """
                </p>
                            </div>

                            <div class="menu-spacer"></div>

                            <button id="btn-ranks">Ranks</button>

                            <div class="button-spacer"></div>

                            <button id="btn-cosmetics">Cosmetics (Coming Soon)</button>

                            <div class="button-spacer"></div>

                            <button id="btn-lootcrates">Lootcrate Keys</button>

                        </div>
                    </div>
                </div>
                """;
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml(username))
                .addEventListener("btn-ranks", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreRanksPage().open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-cosmetics", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreCosmeticsPage().open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-lootcrates", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreLootcratesPage().open(playerRef, store, username, playerName);
                });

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
