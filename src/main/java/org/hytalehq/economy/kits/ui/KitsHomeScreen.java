package org.hytalehq.economy.kits.ui;

import au.ellie.hyui.builders.*;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.KitDefinition;
import org.hytalehq.economy.kits.service.ClaimRuleService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class KitsHomeScreen {

    private final KitsManager plugin;
    private final CommandSender player;
    private final List<Map.Entry<String, KitDefinition>> kitEntries;
    private PageBuilder page;

    public KitsHomeScreen(KitsManager plugin, CommandSender player) {
        this.plugin = plugin;
        this.player = player;
        this.kitEntries = new ArrayList<>(plugin.getKitConfig().getKits().entrySet());
        buildUI();
    }

    private void buildUI() {
        try {
            String playerUuid = getPlayerUuid();

            StringBuilder kitsHtml = new StringBuilder();
            for (int i = 0; i < kitEntries.size(); i++) {
                String kitId = kitEntries.get(i).getKey();
                KitDefinition kit = kitEntries.get(i).getValue();

                boolean hasPermission = plugin.getKitService().hasKitPermission(playerUuid, kit);

                String cardHtml = hasPermission
                    ? buildKitCardHtml(i, kitId, kit, playerUuid)
                    : buildLockedKitCard(i, kit);

                kitsHtml.append(cardHtml);

                if (i < kitEntries.size() - 1) {
                    kitsHtml.append("<div class=\"kit-spacer\"></div>\n");
                }
            }

            String html = buildPageHtml(kitsHtml.toString());

            page = PageBuilder.detachedPage()
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html);

            plugin.getLogger().at(Level.INFO).log("Kits UI built with " + kitEntries.size() + " kits");

        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to build kits UI", e);
        }
    }

    private String buildPageHtml(String kitsHtml) {
        return String.format("""
            <style>

                .page-container { anchor-width: 600; anchor-height: 520; }
                .content { layout-mode: Top; padding: 10; }

                .header-section { anchor-height: 60; layout-mode: Top; padding: 12;
                                  background-color: rgba(0, 0, 0, 0.85); margin-bottom: 12; }
                .title { font-size: 24; text-align: center; color: #ffd700; font-weight: bold; }
                .subtitle { font-size: 12; text-align: center; color: #aaaaaa; }

                .kits-scroll-area { layout-mode: TopScrolling; flex-weight: 1; }

                .kit-card { anchor-height: 125; layout-mode: Top; padding: 10;
                            background-color: rgba(0, 0, 0, 0.8); margin-bottom: 2; }
                .kit-card-content { layout-mode: Top; flex-weight: 1; }
                .kit-actions { layout-mode: Left; anchor-height: 35; margin-top: 6; }

                .kit-card-locked { anchor-height: 120; layout-mode: Top; padding: 10;
                                   background-color: rgba(40, 40, 40, 0.7); margin-bottom: 2; }

                .kit-header { layout-mode: Left; anchor-height: 22; margin-bottom: 4; }
                .kit-name { flex-weight: 1; font-size: 16; font-weight: bold; color: #ffd700; }
                .kit-name-locked { flex-weight: 1; font-size: 16; color: #888888; }

                .badge-available { font-size: 11; color: #00ff00; }
                .badge-unavailable { font-size: 11; color: #ff5555; }
                .badge-locked { font-size: 11; color: #888888; }

                .kit-description { font-size: 11; color: #cccccc; margin-bottom: 4; }
                .kit-description-locked { font-size: 11; color: #777777; margin-bottom: 4; }
                .kit-info { layout-mode: Left; anchor-height: 18; margin-bottom: 2; }
                .kit-info-icon { font-size: 14; anchor-width: 25; }
                .kit-info-text { flex-weight: 1; font-size: 11; color: #ffaa00; }
                .kit-items { font-size: 10; color: #aaaaaa; }
                .perm-info { font-size: 10; color: #ff8888; margin-top: 4; }

                .kit-spacer { anchor-height: 8; }
            </style>
            <div class="page-overlay">
                <div class="decorated-container page-container" data-hyui-title="HYTALEHQ KITS">
                    <div class="container-contents content">
                        <div class="header-section">
                            <p class="title">%s</p>
                            <p class="subtitle">%s</p>
                        </div>
                        <div class="kits-scroll-area">
                            %s
                        </div>
                    </div>
                </div>
            </div>
            """,
            plugin.getKitConfig().getUiTitle(),
            plugin.getKitConfig().getUiSubtitle(),
            kitsHtml
        );
    }

    private String buildKitCardHtml(int index, String kitId, KitDefinition kit, String playerUuid) {
        boolean hasPermission = plugin.getKitService().hasKitPermission(playerUuid, kit);

        if (!hasPermission) {
            return buildLockedKitCard(index, kit);
        }

        ClaimRuleService.ClaimResult claimResult = plugin.getClaimRuleService()
            .canClaim(playerUuid, kitId, kit);

        String badgeText = claimResult.isAllowed() ? "\u2713 Available" : "\u2717 " + claimResult.getReason();
        String badgeClass = claimResult.isAllowed() ? "badge-available" : "badge-unavailable";

        String claimModeIcon = getClaimModeIcon(kit.getClaimMode());
        String claimModeText = getClaimRuleText(kit);

        String itemsSummary = buildItemsSummary(kit);

        String buttonText = claimResult.isAllowed() ? "CLAIM KIT" : "VIEW DETAILS";

        return String.format("""
            <div class="kit-card">
                <div class="kit-card-content">
                    <div class="kit-header">
                        <p class="kit-name">%s</p>
                        <p class="%s">%s</p>
                    </div>
                    <p class="kit-description">%s</p>
                    <div class="kit-info">
                        <p class="kit-info-icon">%s</p>
                        <p class="kit-info-text">%s</p>
                    </div>
                    <p class="kit-items">%s (%d items)</p>
                </div>
                <div class="kit-actions">
                    <button id="kit-%d">%s</button>
                </div>
            </div>
            """,
            escapeHtml(kit.getName()),
            badgeClass,
            badgeText,
            escapeHtml(kit.getDescription()),
            claimModeIcon,
            claimModeText,
            itemsSummary,
            kit.getItems().size(),
            index,
            buttonText
        );
    }

    private String buildLockedKitCard(int index, KitDefinition kit) {
        String permission = kit.getPermission() != null ? kit.getPermission() : "Permission required";
        return String.format("""
            <div class="kit-card-locked">
                <div class="kit-card-content">
                    <div class="kit-header">
                        <p class="kit-name-locked">\uD83D\uDD12 %s</p>
                        <p class="badge-locked">Locked</p>
                    </div>
                    <p class="kit-description-locked">%s</p>
                    <p class="perm-info">Requires: %s</p>
                    <div class="kit-info">
                        <p class="kit-info-icon">%s</p>
                        <p class="kit-info-text">%s</p>
                    </div>
                    <p class="kit-items">%d items</p>
                </div>
                <div class="kit-actions">
                    <button id="kit-%d">LOCKED</button>
                </div>
            </div>
            """,
            escapeHtml(kit.getName()),
            escapeHtml(kit.getDescription()),
            escapeHtml(permission),
            getClaimModeIcon(kit.getClaimMode()),
            getClaimRuleText(kit),
            kit.getItems().size(),
            index
        );
    }

    private String buildItemsSummary(KitDefinition kit) {
        List<KitDefinition.KitItem> items = kit.getItems();
        StringBuilder sb = new StringBuilder();
        int show = Math.min(3, items.size());
        for (int i = 0; i < show; i++) {
            if (i > 0) sb.append(", ");
            sb.append(formatItemName(items.get(i).getItemId()));
            sb.append(" x").append(items.get(i).getAmount());
        }
        if (items.size() > 3) {
            sb.append(" + ").append(items.size() - 3).append(" more");
        }
        return sb.toString();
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

    private String getClaimModeIcon(String claimMode) {
        return switch (claimMode.toLowerCase()) {
            case "one_time" -> "\u2B50";
            case "cooldown" -> "\u23F0";
            case "season" -> "\uD83C\uDF1F";
            default -> "\u2753";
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

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    public void open() {
        plugin.getLogger().at(Level.INFO).log("Opening kits home screen");

        if (!(player instanceof Player playerEntity)) {
            plugin.getLogger().at(Level.WARNING).log("Cannot open UI - sender is not a player");
            return;
        }

        Ref<EntityStore> ref = playerEntity.getReference();
        if (ref != null && ref.isValid()) {
            Store<EntityStore> store = ref.getStore();
            World world = store.getExternalData().getWorld();

            world.execute(() -> {
                PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
                if (playerRef != null) {

                    for (int i = 0; i < kitEntries.size(); i++) {
                        final String kitId = kitEntries.get(i).getKey();
                        final KitDefinition kit = kitEntries.get(i).getValue();

                        page = page.addEventListener("kit-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                            plugin.getLogger().at(Level.INFO).log("Player clicked kit: " + kitId);

                            new KitDetailPage(plugin, player, kitId, kit, getPlayerUuid())
                                .open(playerRef, store);
                        });
                    }

                    page.open(playerRef, store);
                }
            });
        } else {
            plugin.getLogger().at(Level.WARNING).log("Cannot open UI - player ref invalid");
        }
    }

    private String getPlayerUuid() {
        return player.getUuid().toString();
    }
}
