package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.Nametag;
import org.hytalehq.economy.data.NametagManager;

import java.util.List;
import java.util.UUID;

public class NametagsListPage {

    private PageBuilder page;

    public NametagsListPage() {}

    private String buildHtml() {
        List<Nametag> allTags = NametagManager.getInstance().getAllNametags();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .list-container {
                        anchor-width: 680;
                        anchor-height: 540;
                    }
                    .tags-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .tag-row {
                        layout-mode: Left;
                        anchor-height: 70;
                    }
                    .tag-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .tag-name {
                        font-weight: bold;
                        font-size: 16;
                        color: #ffffff;
                    }
                    .tag-details {
                        font-size: 13;
                        color: #aaaaaa;
                    }
                    .tag-actions {
                        layout-mode: Left;
                        anchor-width: 200;
                    }
                    .edit-btn {
                        anchor-width: 95;
                        anchor-height: 42;
                    }
                    .delete-btn {
                        anchor-width: 95;
                        anchor-height: 42;
                    }
                    .tag-spacer {
                        anchor-height: 8;
                    }
                    .empty-text {
                        color: #666666;
                        font-size: 16;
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
                    <div class="decorated-container list-container" data-hyui-title="Manage Nametags">
                        <div class="container-contents">

                            <div class="tags-list">
                """);

        if (allTags.isEmpty()) {
            html.append("<p class=\"empty-text\">No nametags defined.</p>");
        } else {
            for (int i = 0; i < allTags.size(); i++) {
                Nametag tag = allTags.get(i);
                html.append("<div class=\"tag-row\">");

                html.append("<div class=\"tag-info\">");
                html.append("<p class=\"tag-name\">").append(escapeHtml(tag.getName())).append("</p>");

                String details = "ID: " + tag.getId() + " | Prefix: " + tag.getPrefix();
                if (tag.isPurchasable()) {
                    details += " | Price: " + tag.getPrice() + " " + tag.getCurrencyType();
                }
                html.append("<p class=\"tag-details\">").append(escapeHtml(details)).append("</p>");

                html.append("</div>");

                html.append("<div class=\"tag-actions\">");
                html.append("<button id=\"tag-edit-").append(i).append("\" class=\"edit-btn\">Edit</button>");
                html.append("<button id=\"tag-delete-").append(i).append("\" class=\"delete-btn\">Delete</button>");
                html.append("</div>");

                html.append("</div>");
                html.append("<div class=\"tag-spacer\"></div>");
            }
        }

        html.append("""
                            </div>

                            <div class="footer-section">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
                                <button id="btn-create">Create New</button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName) {
        List<Nametag> allTags = NametagManager.getInstance().getAllNametags();

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagsAdminPage().open(playerRef, store, playerUuid, playerName);
                })
                .addEventListener("btn-create", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagEditPage(null).open(playerRef, store, playerUuid, playerName);
                });

        for (int i = 0; i < allTags.size(); i++) {
            final Nametag tag = allTags.get(i);

            page = page.addEventListener("tag-edit-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                new NametagEditPage(tag).open(playerRef, store, playerUuid, playerName);
            });

            page = page.addEventListener("tag-delete-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                NametagManager.getInstance().deleteNametag(tag.getId());
                playerRef.sendMessage(Message.raw("Deleted nametag: " + tag.getName()));
                new NametagsListPage().open(playerRef, store, playerUuid, playerName);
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
