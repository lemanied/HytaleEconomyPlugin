package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.NametagManager;

import java.util.UUID;

public class NametagsAdminPage {

    private PageBuilder page;

    public NametagsAdminPage() {}

    private String buildHtml() {
        int totalTags = NametagManager.getInstance().getAllNametags().size();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .admin-container {
                        anchor-width: 580;
                        anchor-height: 480;
                    }
                    .stats-section {
                        layout-mode: Left;
                        anchor-height: 80;
                    }
                    .stat-box {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .stat-value {
                        font-weight: bold;
                        font-size: 28;
                        color: #ffcc00;
                        text-align: center;
                    }
                    .stat-label {
                        color: #888888;
                        font-size: 14;
                        text-align: center;
                    }
                    .section-spacer {
                        anchor-height: 16;
                    }
                    .actions-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .action-btn {
                        anchor-height: 55;
                    }
                    .action-spacer {
                        anchor-height: 10;
                    }
                    .warning-section {
                        layout-mode: TopScrolling;
                        anchor-height: 50;
                    }
                    .warning-text {
                        color: #ff8888;
                        font-size: 13;
                        text-align: center;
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
                    <div class="decorated-container admin-container" data-hyui-title="Nametag Admin">
                        <div class="container-contents">

                            <div class="stats-section">
                                <div class="stat-box">
                                    <p class="stat-value">""");
        html.append(totalTags);
        html.append("""
                </p>
                                    <p class="stat-label">Total Nametags</p>
                                </div>
                            </div>

                            <div class="section-spacer"></div>

                            <div class="actions-section">
                                <button id="btn-create-tag" class="action-btn">Create New Tag</button>
                                <div class="action-spacer"></div>
                                <button id="btn-manage-tags" class="action-btn">Manage Tags</button>
                                <div class="action-spacer"></div>
                                <button id="btn-assign-tags" class="action-btn">Assign / Remove Tags</button>
                            </div>

                            <div class="warning-section">
                                <p class="warning-text">Changes are saved to nametags.json automatically.</p>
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

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName) {
        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-create-tag", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagEditPage(null).open(playerRef, store, playerUuid, playerName);
                })
                .addEventListener("btn-manage-tags", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagsListPage().open(playerRef, store, playerUuid, playerName);
                })
                .addEventListener("btn-assign-tags", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagAssignPage(null).open(playerRef, store, playerUuid, playerName);
                })
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {

                });

        page.open(store);
    }
}
