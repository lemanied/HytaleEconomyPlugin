package org.hytalehq.economy.kits.service;

import com.hypixel.hytale.server.core.command.system.CommandSender;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.KitConfig;
import org.hytalehq.economy.kits.model.KitDefinition;
import org.hytalehq.economy.kits.util.MessageUtil;
import org.hytalehq.economy.service.PermissionManager;

import java.util.UUID;
import java.util.logging.Level;

public class KitService {

    private final KitsManager plugin;
    private final KitConfig config;
    private final ClaimRuleService claimRuleService;
    private final ItemGrantService itemGrantService;

    public KitService(KitsManager plugin, KitConfig config,
                     ClaimRuleService claimRuleService,
                     ItemGrantService itemGrantService) {
        this.plugin = plugin;
        this.config = config;
        this.claimRuleService = claimRuleService;
        this.itemGrantService = itemGrantService;
    }

    public ClaimRuleService.ClaimResult claimKit(String playerUuid, CommandSender player, String kitId, KitDefinition kit) {
        plugin.getLogger().at(Level.INFO).log("Processing kit claim: player=" + playerUuid + ", kit=" + kitId);

        if (!hasKitPermission(playerUuid, kit)) {
            player.sendMessage(MessageUtil.colorize("&cYou don't have permission to claim this kit."));
            plugin.getLogger().at(Level.INFO).log("Claim denied: no permission for kit " + kitId);
            return new ClaimRuleService.ClaimResult(false, "No permission");
        }

        ClaimRuleService.ClaimResult result = claimRuleService.canClaim(playerUuid, kitId, kit);

        if (!result.isAllowed()) {
            player.sendMessage(MessageUtil.colorize("&c" + result.getReason()));
            plugin.getLogger().at(Level.INFO).log("Claim denied: " + result.getReason());
            return result;
        }

        boolean itemsGranted = itemGrantService.grantItems(player, kit.getItems());

        if (!itemsGranted) {
            player.sendMessage(MessageUtil.colorize("&cFailed to grant items. Please try again."));
            plugin.getLogger().at(Level.WARNING).log("Failed to grant items for kit claim");
            return new ClaimRuleService.ClaimResult(false, "Failed to grant items");
        }

        claimRuleService.recordClaim(playerUuid, kitId, kit);

        player.sendMessage(MessageUtil.colorize("&aSuccessfully claimed " + kit.getName() + "!"));
        plugin.getLogger().at(Level.INFO).log("Kit claimed successfully: " + kitId);

        return new ClaimRuleService.ClaimResult(true, "Success");
    }

    public boolean hasKitPermission(String playerUuid, KitDefinition kit) {
        if (kit.getPermission() == null || kit.getPermission().isEmpty()) {
            return true;
        }
        try {
            UUID uuid = UUID.fromString(playerUuid);
            return PermissionManager.getInstance().hasPermission(uuid, kit.getPermission());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().at(Level.WARNING).log("Invalid UUID for permission check: " + playerUuid);
            return false;
        }
    }
}
