package org.hytalehq.economy.kits.ui;

import au.ellie.hyui.builders.*;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.KitDefinition;
import org.hytalehq.economy.kits.service.ClaimRuleService;

import java.util.logging.Level;

public class KitDetailPage {

    private final KitsManager plugin;
    private final String kitId;
    private final KitDefinition kit;
    private final String playerUuid;
    private final CommandSender player;
    private PageBuilder page;

    public KitDetailPage(KitsManager plugin, CommandSender player, String kitId, KitDefinition kit, String playerUuid) {
        this.plugin = plugin;
        this.player = player;
        this.kitId = kitId;
        this.kit = kit;
        this.playerUuid = playerUuid;
        buildUI();
    }

    private void buildUI() {
        try {

            ClaimRuleService.ClaimResult result = plugin.getClaimRuleService()
                .canClaim(playerUuid, kitId, kit);

            String statusText = result.isAllowed() ? "? Available to Claim" : "? " + result.getReason();
            String statusClass = result.isAllowed() ? "status-available" : "status-unavailable";

            String cooldownText = "? " + getClaimRuleText(kit);

            StringBuilder itemsList = new StringBuilder();
            for (KitDefinition.KitItem item : kit.getItems()) {
                String itemName = formatItemName(item.getItemId());
                itemsList.append(String.format(
                    "<div class=\"item-entry\">" +
                    "<p class=\"item-bullet\">\u2022</p>" +
                    "<p class=\"item-name\">%s</p>" +
                    "<p class=\"item-amount\">x%d</p>" +
                    "</div>",
                    itemName, item.getAmount()
                ));
            }

            String html = String.format("""
                <style>
                    .page-container {
                        anchor-width: 500;
                        anchor-height: 520;
                    }
                    .content {
                        layout-mode: Top;
                        padding: 15;
                    }

                    .header-section {
                        anchor-height: 70;
                        layout-mode: Top;
                        padding: 12;
                        background-color: rgba(0, 0, 0, 0.85);
                        margin-bottom: 12;
                    }
                    .kit-title {
                        font-size: 22;
                        text-align: center;
                        color: #ffd700;
                        font-weight: bold;
                        margin-bottom: 6;
                    }
                    .kit-subtitle {
                        font-size: 11;
                        text-align: center;
                        color: #aaaaaa;
                    }

                    .status-section {
                        anchor-height: 40;
                        layout-mode: Top;
                        padding: 10;
                        background-color: rgba(0, 0, 0, 0.7);
                        margin-bottom: 10;
                    }
                    .status-available {
                        font-size: 14;
                        text-align: center;
                        color: #00ff00;
                        font-weight: bold;
                    }
                    .status-unavailable {
                        font-size: 14;
                        text-align: center;
                        color: #ff5555;
                        font-weight: bold;
                    }

                    .cooldown-section {
                        anchor-height: 32;
                        layout-mode: Top;
                        padding: 8;
                        background-color: rgba(0, 0, 0, 0.6);
                        margin-bottom: 12;
                    }
                    .cooldown-text {
                        font-size: 12;
                        text-align: center;
                        color: #ffaa00;
                    }

                    .items-section {
                        layout-mode: Top;
                        margin-bottom: 10;
                    }
                    .items-header {
                        anchor-height: 32;
                        padding: 8;
                        background-color: rgba(0, 0, 0, 0.75);
                    }
                    .items-header-text {
                        font-size: 13;
                        text-align: center;
                        color: #ffd700;
                        font-weight: bold;
                    }
                    .items-container {
                        anchor-height: 190;
                        layout-mode: TopScrolling;
                        padding: 10;
                        background-color: rgba(0, 0, 0, 0.85);
                    }
                    .item-entry {
                        anchor-height: 22;
                        layout-mode: Left;
                        padding: 3;
                        margin-bottom: 2;
                    }
                    .item-bullet {
                        font-size: 12;
                        color: #00ff00;
                        margin-right: 8;
                        anchor-width: 20;
                    }
                    .item-name {
                        font-size: 12;
                        color: #ffffff;
                        flex-weight: 1;
                    }
                    .item-amount {
                        font-size: 12;
                        color: #00ff00;
                        font-weight: bold;
                        anchor-width: 50;
                    }

                    .button-section {
                        anchor-height: 50;
                        layout-mode: Left;
                        padding: 4;
                    }
                    .claim-button-wrapper {
                        flex-weight: 1;
                        margin-right: 8;
                        layout-mode: Top;
                    }
                    .back-button-wrapper {
                        flex-weight: 1;
                        layout-mode: Top;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container page-container" data-hyui-title="HYTALEHQ KITS">
                        <div class="container-contents content">

                            <!-- Header -->
                            <div class="header-section">
                                <p class="kit-title">%s</p>
                                <p class="kit-subtitle">%s</p>
                            </div>

                            <!-- Status -->
                            <div class="status-section">
                                <p class="%s">%s</p>
                            </div>

                            <!-- Cooldown -->
                            <div class="cooldown-section">
                                <p class="cooldown-text">%s</p>
                            </div>

                            <!-- Items -->
                            <div class="items-section">
                                <div class="items-header">
                                    <p class="items-header-text">Kit Contents (%d items)</p>
                                </div>
                                <div class="items-container">
                                    %s
                                </div>
                            </div>

                            <!-- Buttons -->
                            <div class="button-section">
                                <div class="claim-button-wrapper">
                                    <button id="claimButton">CLAIM %s</button>
                                </div>
                                <div class="back-button-wrapper">
                                    <button id="backButton">BACK</button>
                                </div>
                            </div>

                        </div>
                    </div>
                </div>
                """,
                kit.getName(),
                kit.getDescription(),
                statusClass,
                statusText,
                cooldownText,
                kit.getItems().size(),
                itemsList.toString(),
                kit.getName().toUpperCase()
            );

            page = PageBuilder.detachedPage()
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html);

            plugin.getLogger().at(Level.INFO).log("Kit detail UI built for: " + kit.getName());

        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to build kit detail UI", e);
        }
    }

    private String getClaimRuleText(KitDefinition kit) {
        return switch (kit.getClaimMode().toLowerCase()) {
            case "one_time" -> "One-time claim only";
            case "cooldown" -> {
                long hours = kit.getCooldownSeconds() / 3600;
                long minutes = (kit.getCooldownSeconds() % 3600) / 60;
                if (hours > 0) {
                    yield String.format("Cooldown: %d hour%s", hours, hours > 1 ? "s" : "");
                } else {
                    yield String.format("Cooldown: %d minute%s", minutes, minutes > 1 ? "s" : "");
                }
            }
            case "season" -> "Once per season";
            default -> "Unknown claim mode";
        };
    }

    private String formatItemName(String itemId) {
        String[] parts = itemId.split("_");
        if (parts.length >= 2) {
            StringBuilder name = new StringBuilder();
            for (int i = 1; i < parts.length; i++) {
                if (i > 1) name.append(" ");
                name.append(parts[i]);
            }
            return name.toString();
        }
        return itemId;
    }

    private void claimKit(PlayerRef playerRef, Store<EntityStore> store) {
        plugin.getLogger().at(Level.INFO).log("Player attempting to claim kit: " + kitId);

        ClaimRuleService.ClaimResult result = plugin.getKitService()
            .claimKit(playerUuid, player, kitId, kit);

        if (result.isAllowed()) {
            plugin.getLogger().at(Level.INFO).log("Kit claimed successfully, refreshing detail page");

            buildUI();
            open(playerRef, store);
        } else {
            plugin.getLogger().at(Level.INFO).log("Kit claim failed: " + result.getReason());
        }
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store) {
        plugin.getLogger().at(Level.INFO).log("Opening kit detail page for: " + kit.getName());

        page.addEventListener("claimButton", CustomUIEventBindingType.Activating, (data, ctx) -> {
            claimKit(playerRef, store);
        });

        page.addEventListener("backButton", CustomUIEventBindingType.Activating, (data, ctx) -> {

            new KitsHomeScreen(plugin, player).open();
        });

        page.open(playerRef, store);
    }
}
