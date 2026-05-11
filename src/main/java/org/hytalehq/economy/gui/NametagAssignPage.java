package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.*;

import java.util.List;
import java.util.UUID;

public class NametagAssignPage {

    private PageBuilder page;
    private final String targetUsername;

    public NametagAssignPage(String targetUsername) {
        this.targetUsername = targetUsername;
    }

    private String buildHtml() {
        List<Nametag> allTags = NametagManager.getInstance().getAllNametags();

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .assign-container {
                        anchor-width: 680;
                        anchor-height: 580;
                    }
                    .search-section {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .search-label {
                        anchor-width: 140;
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .search-input {
                        flex-weight: 1;
                    }
                    .search-btn {
                        anchor-width: 110;
                        anchor-height: 42;
                    }
                    .section-spacer {
                        anchor-height: 12;
                    }
                    .player-info {
                        layout-mode: Left;
                        anchor-height: 45;
                    }
                    .player-label {
                        flex-weight: 1;
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .player-value {
                        color: #ffcc00;
                        font-weight: bold;
                        font-size: 15;
                    }
                    .tags-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .tag-row {
                        layout-mode: Left;
                        anchor-height: 60;
                    }
                    .tag-row-owned {
                        layout-mode: Left;
                        anchor-height: 50;
                        background-color: #1a2e1a 3;
                    }
                    .tag-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .tag-name {
                        font-weight: bold;
                        font-size: 13;
                        color: #ffffff;
                    }
                    .tag-name-owned {
                        font-weight: bold;
                        font-size: 13;
                        color: #55ff55;
                    }
                    .tag-prefix-text {
                        font-size: 11;
                        color: #aaaaaa;
                    }
                    .give-btn {
                        anchor-width: 100;
                        anchor-height: 35;
                    }
                    .revoke-btn {
                        anchor-width: 100;
                        anchor-height: 35;
                    }
                    .tag-spacer {
                        anchor-height: 5;
                    }
                    .empty-text {
                        color: #666666;
                        font-size: 14;
                        text-align: center;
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
                    <div class="decorated-container assign-container" data-hyui-title="Assign Nametags">
                        <div class="container-contents">

                            <div class="search-section">
                                <p class="search-label">Player Name:</p>
                                <input id="input-player-name" type="text" class="search-input" value=\"""");
        html.append(targetUsername != null ? escapeHtml(targetUsername) : "");
        html.append("""
                " placeholder="Enter player name">
                                <button id="btn-search" class="search-btn">Search</button>
                            </div>

                            <div class="section-spacer"></div>
                """);

        if (targetUsername != null) {
            GlobalPlayerData targetData = GlobalPlayerDataManager.getInstance().getPlayer(targetUsername);
            if (targetData != null) {
                List<String> ownedTags = targetData.getOwnedTags();
                String currentTag = targetData.getCurrentTag();

                html.append("<div class=\"player-info\">");
                html.append("<p class=\"player-label\">Player: ").append(escapeHtml(targetUsername)).append("</p>");
                html.append("<p class=\"player-label\">Owned: ").append(ownedTags.size()).append("</p>");

                String currentDisplay = currentTag != null ? currentTag : "None";
                html.append("<p class=\"player-value\">Active: ").append(escapeHtml(currentDisplay)).append("</p>");
                html.append("</div>");
                html.append("<div class=\"section-spacer\"></div>");

                html.append("<div class=\"tags-list\">");
                for (int i = 0; i < allTags.size(); i++) {
                    Nametag tag = allTags.get(i);
                    boolean isOwned = ownedTags.contains(tag.getId());

                    String rowClass = isOwned ? "tag-row-owned" : "tag-row";
                    html.append("<div class=\"").append(rowClass).append("\">");

                    html.append("<div class=\"tag-info\">");
                    String nameClass = isOwned ? "tag-name-owned" : "tag-name";
                    html.append("<p class=\"").append(nameClass).append("\">").append(escapeHtml(tag.getName())).append("</p>");
                    html.append("<p class=\"tag-prefix-text\">Prefix: ").append(escapeHtml(tag.getPrefix())).append("</p>");
                    html.append("</div>");

                    if (isOwned) {
                        html.append("<button id=\"tag-revoke-").append(i).append("\" class=\"revoke-btn\">Revoke</button>");
                    } else {
                        html.append("<button id=\"tag-give-").append(i).append("\" class=\"give-btn\">Give</button>");
                    }

                    html.append("</div>");
                    html.append("<div class=\"tag-spacer\"></div>");
                }
                html.append("</div>");
            } else {
                html.append("<div class=\"tags-list\">");
                html.append("<p class=\"empty-text\">Player '").append(escapeHtml(targetUsername)).append("' not found.</p>");
                html.append("</div>");
            }
        } else {
            html.append("<div class=\"tags-list\">");
            html.append("<p class=\"empty-text\">Search for a player to manage their nametags.</p>");
            html.append("</div>");
        }

        html.append("""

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
        List<Nametag> allTags = NametagManager.getInstance().getAllNametags();

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagsAdminPage().open(playerRef, store, playerUuid, playerName);
                })
                .addEventListener("btn-search", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    String searchName = ctx.getValue("input-player-name", String.class).orElse("").trim().toLowerCase();
                    if (searchName.isEmpty()) {
                        playerRef.sendMessage(Message.raw("Enter a player name."));
                        return;
                    }
                    new NametagAssignPage(searchName).open(playerRef, store, playerUuid, playerName);
                });

        if (targetUsername != null) {
            GlobalPlayerData targetData = GlobalPlayerDataManager.getInstance().getPlayer(targetUsername);
            if (targetData != null) {
                List<String> ownedTags = targetData.getOwnedTags();

                for (int i = 0; i < allTags.size(); i++) {
                    final Nametag tag = allTags.get(i);
                    boolean isOwned = ownedTags.contains(tag.getId());

                    if (isOwned) {
                        page = page.addEventListener("tag-revoke-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {

                            String currentTag = GlobalPlayerDataManager.getInstance().getCurrentTag(targetUsername);
                            if (tag.getId().equals(currentTag)) {
                                NametagManager.getInstance().removeCurrentTag(targetUsername);
                            }
                            GlobalPlayerDataManager.getInstance().removeTag(targetUsername, tag.getId());
                            playerRef.sendMessage(Message.raw("Revoked '" + tag.getName() + "' from " + targetUsername));
                            new NametagAssignPage(targetUsername).open(playerRef, store, playerUuid, playerName);
                        });
                    } else {
                        page = page.addEventListener("tag-give-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                            GlobalPlayerDataManager.getInstance().addTag(targetUsername, tag.getId());
                            playerRef.sendMessage(Message.raw("Gave '" + tag.getName() + "' to " + targetUsername));
                            new NametagAssignPage(targetUsername).open(playerRef, store, playerUuid, playerName);
                        });
                    }
                }
            }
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
