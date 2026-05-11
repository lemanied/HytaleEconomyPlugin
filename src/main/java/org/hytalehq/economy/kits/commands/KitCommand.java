package org.hytalehq.economy.kits.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.KitDefinition;
import org.hytalehq.economy.kits.service.ClaimRuleService;
import org.hytalehq.economy.kits.ui.KitsHomeScreen;
import org.hytalehq.economy.kits.util.MessageUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class KitCommand extends AbstractCommand {

    private final KitsManager plugin;

    public KitCommand(KitsManager plugin) {
        super("kit", "Open the kits menu or claim a kit");
        this.plugin = plugin;
        setAllowsExtraArguments(true);
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    @Nullable
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        plugin.getLogger().at(Level.INFO).log("[KitCommand] Execute: " + context.getInputString());

        try {

            String input = context.getInputString().trim();
            String kitId = null;
            if (input.length() > "kit".length()) {
                kitId = input.substring("kit".length()).trim();
                if (kitId.isEmpty()) {
                    kitId = null;
                }
            }

            if (kitId != null) {

                claimKitById(context, kitId);
            } else {

                KitsHomeScreen screen = new KitsHomeScreen(plugin, context.sender());
                screen.open();
            }

        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to process kit command", e);
            context.sendMessage(MessageUtil.colorize("&cFailed to process kit command. Please try again."));
        }

        return CompletableFuture.completedFuture(null);
    }

    private void claimKitById(CommandContext context, String kitId) {
        KitDefinition kit = plugin.getKitConfig().getKit(kitId);

        if (kit == null) {
            context.sendMessage(MessageUtil.colorize("&cKit not found: " + kitId));
            context.sendMessage(MessageUtil.colorize("&7Use /kit to see available kits."));
            return;
        }

        String playerUuid = context.sender().getUuid().toString();
        ClaimRuleService.ClaimResult result = plugin.getKitService()
            .claimKit(playerUuid, context.sender(), kitId, kit);

        if (result.isAllowed()) {
            context.sendMessage(MessageUtil.colorize("&a\u2713 Claimed " + kit.getName() + "!"));
            context.sendMessage(MessageUtil.colorize("&7Items have been added to your inventory."));
        } else {
            context.sendMessage(MessageUtil.colorize("&c\u2717 Cannot claim kit"));
            context.sendMessage(MessageUtil.colorize("&7Reason: " + result.getReason()));
        }
    }
}
