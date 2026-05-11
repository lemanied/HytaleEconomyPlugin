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
import org.hytalehq.economy.data.*;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class NametagsPage {

    private PageBuilder page;

    public NametagsPage() {}

    private String buildHtml(String username, Store<EntityStore> store) {
        List<Nametag> allTags = NametagManager.getInstance().getAllNametags();
        GlobalPlayerData data = GlobalPlayerDataManager.getInstance().getOrCreatePlayer(username);
        List<String> ownedTags = data.getOwnedTags();
        String currentTagId = data.getCurrentTag();

        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);

        PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
        long coinBalance = pdm != null ? pdm.getBalance(username) : 0;
        String coinSymbol = EconomyPlugin.getInstance().getConfigManager().getConfig().currency.symbol;

        String currentTagDisplay = "None";
        if (currentTagId != null) {
            Nametag current = NametagManager.getInstance().getById(currentTagId);
            if (current != null) {
                currentTagDisplay = current.getPrefix() + " " + current.getName();
            }
        }

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .nametags-container {
                        anchor-width: 620;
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
                        color: #ffcc00;
                        font-weight: bold;
                        font-size: 16;
                    }
                    .section-spacer {
                        anchor-height: 10;
                    }
                    .tags-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .tag-row {
                        layout-mode: Left;
                        anchor-height: 70;
                    }
                    .tag-row-active {
                        layout-mode: Left;
                        anchor-height: 70;
                    }
                    .tag-row-purchasable {
                        layout-mode: Left;
                        anchor-height: 70;
                    }
                    .tag-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .tag-name-active {
                        font-weight: bold;
                        font-size: 16;
                        color: #55ff55;
                    }
                    .tag-name-owned {
                        font-weight: bold;
                        font-size: 16;
                        color: #ffffff;
                    }
                    .tag-name-purchasable {
                        font-weight: bold;
                        font-size: 16;
                        color: #ffdd55;
                    }
                    .tag-name-locked {
                        font-weight: bold;
                        font-size: 16;
                        color: #666666;
                    }
                    .tag-prefix {
                        font-size: 14;
                        color: #aaaaaa;
                    }
                    .tag-prefix-locked {
                        font-size: 14;
                        color: #555555;
                    }
                    .tag-status {
                        anchor-width: 150;
                        font-size: 14;
                        font-weight: bold;
                    }
                    .status-active {
                        color: #55ff55;
                    }
                    .status-locked {
                        color: #666666;
                    }
                    .tag-apply-btn {
                        anchor-width: 150;
                        anchor-height: 45;
                    }
                    .tag-buy-btn {
                        anchor-width: 150;
                        anchor-height: 45;
                    }
                    .tag-spacer {
                        anchor-height: 8;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .remove-btn {
                        anchor-width: 160;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container nametags-container" data-hyui-title="Nametags">
                        <div class="container-contents">

                            <div class="header-section">
                                <p class="header-label">Active Tag:</p>
                                <p class="header-value">""");
        html.append(escapeHtml(currentTagDisplay));
        html.append("""
                </p>
                            </div>

                            <div class="section-spacer"></div>

                            <div class="tags-list">
                """);

        for (int i = 0; i < allTags.size(); i++) {
            Nametag tag = allTags.get(i);
            boolean isOwned = ownedTags.contains(tag.getId());
            boolean isActive = tag.getId().equals(currentTagId);
            boolean isPurchasable = !isOwned && tag.isPurchasable();
            boolean canAfford = false;

            if (isPurchasable) {
                if (tag.usesGems()) {
                    canAfford = gemBalance >= tag.getPrice();
                } else {
                    canAfford = coinBalance >= tag.getPrice();
                }
            }

            String rowClass;
            if (isActive) {
                rowClass = "tag-row-active";
            } else if (isPurchasable && canAfford) {
                rowClass = "tag-row-purchasable";
            } else {
                rowClass = "tag-row";
            }

            html.append("<div class=\"").append(rowClass).append("\">");

            html.append("<div class=\"tag-info\">");

            String nameClass;
            if (isActive) nameClass = "tag-name-active";
            else if (isOwned) nameClass = "tag-name-owned";
            else if (isPurchasable && canAfford) nameClass = "tag-name-purchasable";
            else nameClass = "tag-name-locked";

            html.append("<p class=\"").append(nameClass).append("\">").append(escapeHtml(tag.getName())).append("</p>");

            String prefixClass = (isOwned || isActive) ? "tag-prefix" : "tag-prefix-locked";
            html.append("<p class=\"").append(prefixClass).append("\">Prefix: ").append(escapeHtml(tag.getPrefix())).append("</p>");

            html.append("</div>");

            if (isActive) {
                html.append("<p class=\"tag-status status-active\">[ACTIVE]</p>");
            } else if (isOwned) {
                html.append("<button id=\"tag-apply-").append(i).append("\" class=\"tag-apply-btn\">Apply</button>");
            } else if (isPurchasable && canAfford) {
                String priceText;
                if (tag.getPrice() == 0) {
                    priceText = "Claim - Free";
                } else if (tag.usesGems()) {
                    priceText = "Buy - " + formatNumber(tag.getPrice()) + " " + gemName;
                } else {
                    priceText = "Buy - " + coinSymbol + formatNumber(tag.getPrice());
                }
                html.append("<button id=\"tag-buy-").append(i).append("\" class=\"tag-buy-btn\">").append(escapeHtml(priceText)).append("</button>");
            } else {

                String lockText = "[LOCKED]";
                if (isPurchasable) {
                    if (tag.usesGems()) {
                        lockText = formatNumber(tag.getPrice()) + " " + gemName;
                    } else {
                        lockText = coinSymbol + formatNumber(tag.getPrice());
                    }
                }
                html.append("<p class=\"tag-status status-locked\">").append(escapeHtml(lockText)).append("</p>");
            }

            html.append("</div>");
            html.append("<div class=\"tag-spacer\"></div>");
        }

        html.append("""
                            </div>

                            <div class="footer-section">
                """);

        if (currentTagId != null) {
            html.append("<button id=\"btn-remove-tag\" class=\"remove-btn\">Remove Tag</button>");
        }

        html.append("""
                                <div class="spacer"></div>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        List<Nametag> allTags = NametagManager.getInstance().getAllNametags();
        GlobalPlayerData data = GlobalPlayerDataManager.getInstance().getOrCreatePlayer(username);
        List<String> ownedTags = data.getOwnedTags();
        String currentTagId = data.getCurrentTag();

        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency;
        String gemName = premiumConfig != null ? premiumConfig.namePlural : "Gems";
        long gemBalance = GlobalPlayerDataManager.getInstance().getPremiumBalance(username);

        PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
        long coinBalance = pdm != null ? pdm.getBalance(username) : 0;

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml(username, store));

        if (currentTagId != null) {
            page = page.addEventListener("btn-remove-tag", CustomUIEventBindingType.Activating, (d, ctx) -> {
                NametagManager.getInstance().removeCurrentTag(username);
                playerRef.sendMessage(Message.raw("Nametag removed."));
                new NametagsPage().open(playerRef, store, username, playerName);
            });
        }

        for (int i = 0; i < allTags.size(); i++) {
            Nametag tag = allTags.get(i);
            boolean isOwned = ownedTags.contains(tag.getId());
            boolean isActive = tag.getId().equals(currentTagId);
            boolean isPurchasable = !isOwned && tag.isPurchasable();

            if (isOwned && !isActive) {
                final String tagId = tag.getId();
                final String tagName = tag.getName();
                page = page.addEventListener("tag-apply-" + i, CustomUIEventBindingType.Activating, (d, ctx) -> {
                    NametagManager.getInstance().applyTag(username, tagId);
                    playerRef.sendMessage(Message.raw("Applied nametag: " + tagName));
                    new NametagsPage().open(playerRef, store, username, playerName);
                });
            } else if (isPurchasable) {
                boolean canAfford;
                if (tag.usesGems()) {
                    canAfford = gemBalance >= tag.getPrice();
                } else {
                    canAfford = coinBalance >= tag.getPrice();
                }

                if (canAfford) {
                    final String tagId = tag.getId();
                    final String tagName = tag.getName();
                    final Nametag buyTag = tag;
                    page = page.addEventListener("tag-buy-" + i, CustomUIEventBindingType.Activating, (d, ctx) -> {

                        boolean deducted;
                        if (buyTag.usesGems()) {
                            if (buyTag.getPrice() == 0) {
                                deducted = true;
                            } else {
                                deducted = GlobalPlayerDataManager.getInstance().removePremiumBalance(username, buyTag.getPrice());
                            }
                        } else {
                            if (buyTag.getPrice() == 0) {
                                deducted = true;
                            } else {
                                PlayerDataManager purchasePdm = EconomyPlugin.getInstance().getPlayerManager(store);
                                deducted = purchasePdm != null && purchasePdm.removeBalance(username, buyTag.getPrice());
                            }
                        }

                        if (deducted) {
                            GlobalPlayerDataManager.getInstance().addTag(username, tagId);
                            playerRef.sendMessage(Message.raw("Purchased nametag: " + tagName));
                        } else {
                            playerRef.sendMessage(Message.raw("Insufficient funds to purchase this nametag."));
                        }
                        new NametagsPage().open(playerRef, store, username, playerName);
                    });
                }
            }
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
