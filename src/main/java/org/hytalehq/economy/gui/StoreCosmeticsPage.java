package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.CosmeticsData;
import org.hytalehq.economy.data.CosmeticsManager;

import java.util.List;

public class StoreCosmeticsPage {

    private PageBuilder page;

    public StoreCosmeticsPage() {}

    private String buildHtml() {
        List<CosmeticsData.CosmeticItem> items = CosmeticsManager.getInstance().getItems();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .cosmetics-container {
                        anchor-width: 650;
                        anchor-height: 520;
                    }
                    .info-banner {
                        layout-mode: TopScrolling;
                        anchor-height: 50;
                    }
                    .info-text {
                        color: #ffcc00;
                        font-size: 15;
                        font-weight: bold;
                    }
                    .section-spacer {
                        anchor-height: 12;
                    }
                    .cosmetics-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .cosmetic-btn {
                        anchor-height: 65;
                    }
                    .cosmetic-spacer {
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
                    <div class="decorated-container cosmetics-container" data-hyui-title="Cosmetics (Coming Soon)">
                        <div class="container-contents">

                            <div class="info-banner">
                                <p class="info-text">These features are coming soon! Click to show your interest.</p>
                            </div>

                            <div class="section-spacer"></div>

                            <div class="cosmetics-list">
                """);

        for (int i = 0; i < items.size(); i++) {
            CosmeticsData.CosmeticItem item = items.get(i);
            html.append("<button id=\"cosmetic-").append(i).append("\" class=\"cosmetic-btn\">");
            html.append(escapeHtml(item.getName()));
            html.append(" - ");
            html.append(escapeHtml(item.getDescription()));
            html.append("</button>");
            html.append("<div class=\"cosmetic-spacer\"></div>");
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
        List<CosmeticsData.CosmeticItem> items = CosmeticsManager.getInstance().getItems();

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new StoreMainMenu().open(playerRef, store, username, playerName);
                });

        for (int i = 0; i < items.size(); i++) {
            final CosmeticsData.CosmeticItem item = items.get(i);
            page = page.addEventListener("cosmetic-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {

                CosmeticsManager.getInstance().trackClick(item.getId());

                ctx.getPage().ifPresent(p -> p.close());
                playerRef.sendMessage(Message.raw("This feature is currently in development, thank you for showing interest!"));
            });
        }

        page.open(store);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
