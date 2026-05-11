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

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class NametagEditPage {

    private PageBuilder page;
    private final Nametag existingTag;
    private final boolean isCreateMode;

    public NametagEditPage(Nametag existingTag) {
        this.existingTag = existingTag;
        this.isCreateMode = (existingTag == null);
    }

    private String buildHtml() {
        String title = isCreateMode ? "Create Nametag" : "Edit Nametag";
        String buttonLabel = isCreateMode ? "Create" : "Save";

        String nameValue = isCreateMode ? "" : existingTag.getName();
        String prefixValue = isCreateMode ? "" : existingTag.getPrefix();
        String commandsValue = isCreateMode ? "" : String.join("; ", existingTag.getCommands());
        String removeCommandsValue = isCreateMode ? "" : String.join("; ", existingTag.getRemoveCommands());
        String priceValue = isCreateMode ? "-1" : String.valueOf(existingTag.getPrice());
        String currencyValue = isCreateMode ? "gems" : existingTag.getCurrencyType();
        String achievementValue = isCreateMode ? "" : (existingTag.getAchievementId() != null ? existingTag.getAchievementId() : "");

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .edit-container {
                        anchor-width: 680;
                        anchor-height: 600;
                    }
                    .form-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .form-row {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .form-label {
                        anchor-width: 170;
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .form-input {
                        flex-weight: 1;
                    }
                    .form-spacer {
                        anchor-height: 8;
                    }
                    .hint-text {
                        color: #666666;
                        font-size: 12;
                        text-align: center;
                    }
                    .id-display {
                        color: #888888;
                        font-size: 13;
                        text-align: center;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .cancel-btn {
                        anchor-width: 100;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .save-btn {
                        anchor-width: 120;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container edit-container" data-hyui-title=\"""");
        html.append(title);
        html.append("""
                ">
                        <div class="container-contents">

                            <div class="form-section">
                """);

        if (isCreateMode) {
            html.append("""
                                <div class="form-row">
                                    <p class="form-label">Tag ID:</p>
                                    <input id="input-id" type="text" class="form-input" value="" placeholder="unique_tag_id">
                                </div>
                                <p class="hint-text">Lowercase letters, numbers, underscores only</p>
                                <div class="form-spacer"></div>
                    """);
        } else {
            html.append("<p class=\"id-display\">Tag ID: ").append(escapeHtml(existingTag.getId())).append("</p>");
            html.append("<div class=\"form-spacer\"></div>");
        }

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Display Name:</p>
                                    <input id="input-name" type="text" class="form-input" value=\"""");
        html.append(escapeHtml(nameValue));
        html.append("""
                " placeholder="Tag display name">
                                </div>
                                <div class="form-spacer"></div>
                """);

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Prefix:</p>
                                    <input id="input-prefix" type="text" class="form-input" value=\"""");
        html.append(escapeHtml(prefixValue));
        html.append("""
                " placeholder="[TAG]">
                                </div>
                                <div class="form-spacer"></div>
                """);

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Apply Commands:</p>
                                    <input id="input-commands" type="text" class="form-input" value=\"""");
        html.append(escapeHtml(commandsValue));
        html.append("""
                " placeholder="lp user {player} meta setprefix ...">
                                </div>
                                <p class="hint-text">Separate multiple commands with semicolons (;)</p>
                                <div class="form-spacer"></div>
                """);

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Remove Commands:</p>
                                    <input id="input-remove-commands" type="text" class="form-input" value=\"""");
        html.append(escapeHtml(removeCommandsValue));
        html.append("""
                " placeholder="lp user {player} meta removeprefix ...">
                                </div>
                                <div class="form-spacer"></div>
                """);

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Price (-1 = N/A):</p>
                                    <input id="input-price" type="text" class="form-input" value=\"""");
        html.append(priceValue);
        html.append("""
                " placeholder="-1">
                                </div>
                                <div class="form-spacer"></div>
                """);

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Currency Type:</p>
                                    <input id="input-currency" type="text" class="form-input" value=\"""");
        html.append(escapeHtml(currencyValue));
        html.append("""
                " placeholder="gems or coins">
                                </div>
                                <div class="form-spacer"></div>
                """);

        html.append("""
                                <div class="form-row">
                                    <p class="form-label">Achievement ID:</p>
                                    <input id="input-achievement" type="text" class="form-input" value=\"""");
        html.append(escapeHtml(achievementValue));
        html.append("""
                " placeholder="Leave empty for none">
                                </div>

                            </div>

                            <div class="footer-section">
                                <button id="btn-cancel" class="cancel-btn">Cancel</button>
                                <div class="spacer"></div>
                                <button id="btn-save" class="save-btn">""");
        html.append(buttonLabel);
        html.append("""
                </button>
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
                .addEventListener("btn-cancel", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new NametagsListPage().open(playerRef, store, playerUuid, playerName);
                })
                .addEventListener("btn-save", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    String name = ctx.getValue("input-name", String.class).orElse("").trim();
                    String prefix = ctx.getValue("input-prefix", String.class).orElse("").trim();
                    String commandsStr = ctx.getValue("input-commands", String.class).orElse("").trim();
                    String removeCommandsStr = ctx.getValue("input-remove-commands", String.class).orElse("").trim();
                    String priceStr = ctx.getValue("input-price", String.class).orElse("-1").trim();
                    String currency = ctx.getValue("input-currency", String.class).orElse("gems").trim().toLowerCase();
                    String achievementId = ctx.getValue("input-achievement", String.class).orElse("").trim();

                    if (name.isEmpty() || prefix.isEmpty()) {
                        playerRef.sendMessage(Message.raw("Name and prefix cannot be empty."));
                        return;
                    }

                    List<String> commands = Arrays.stream(commandsStr.split(";"))
                            .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
                    List<String> removeCommands = Arrays.stream(removeCommandsStr.split(";"))
                            .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());

                    long price;
                    try {
                        price = Long.parseLong(priceStr);
                    } catch (NumberFormatException e) {
                        playerRef.sendMessage(Message.raw("Price must be a number (-1 for not purchasable)."));
                        return;
                    }

                    if (!currency.equals("gems") && !currency.equals("coins")) {
                        playerRef.sendMessage(Message.raw("Currency type must be 'gems' or 'coins'."));
                        return;
                    }

                    String achId = achievementId.isEmpty() ? null : achievementId;

                    if (isCreateMode) {
                        String id = ctx.getValue("input-id", String.class).orElse("").trim().toLowerCase().replace(" ", "_");
                        if (id.isEmpty() || !id.matches("[a-z0-9_]+")) {
                            playerRef.sendMessage(Message.raw("ID must be lowercase letters, numbers, underscores only."));
                            return;
                        }

                        Nametag created = NametagManager.getInstance().createNametag(
                                id, name, prefix, commands, removeCommands, price, currency, achId);
                        if (created != null) {
                            playerRef.sendMessage(Message.raw("Created nametag: " + name));
                            new NametagsListPage().open(playerRef, store, playerUuid, playerName);
                        } else {
                            playerRef.sendMessage(Message.raw("A nametag with this ID already exists."));
                        }
                    } else {
                        NametagManager.getInstance().updateNametag(
                                existingTag.getId(), name, prefix, commands, removeCommands, price, currency, achId);
                        playerRef.sendMessage(Message.raw("Updated nametag: " + name));
                        new NametagsListPage().open(playerRef, store, playerUuid, playerName);
                    }
                });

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
