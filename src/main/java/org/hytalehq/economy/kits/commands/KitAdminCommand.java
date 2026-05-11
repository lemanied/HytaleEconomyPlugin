package org.hytalehq.economy.kits.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.util.MessageUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class KitAdminCommand extends AbstractCommand {

    private final KitsManager plugin;
    private final RequiredArg<String> actionArg;
    private final RequiredArg<String> targetArg;

    public KitAdminCommand(KitsManager plugin) {
        super("kitadmin", "Admin commands for kit management");
        this.plugin = plugin;
        setAllowsExtraArguments(true);

        this.actionArg = withRequiredArg("action", "Action to perform (reset)", ArgTypes.STRING);
        this.targetArg = withRequiredArg("target", "Player name or 'all'", ArgTypes.STRING);
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    @Nullable
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        plugin.getLogger().at(Level.INFO).log("[KitAdminCommand] Execute: " + context.getInputString());

        String action = context.get(actionArg);
        String target = context.get(targetArg);

        String kitId = parseOptionalKitId(context.getInputString());

        if ("reset".equalsIgnoreCase(action)) {
            handleReset(context, target, kitId);
        } else {
            context.sendMessage(MessageUtil.colorize("&cUnknown action: " + action));
            context.sendMessage(MessageUtil.colorize("&eUsage: /kitadmin reset <player|all> [kitId]"));
        }

        return CompletableFuture.completedFuture(null);
    }

    private String parseOptionalKitId(String input) {
        String[] parts = input.trim().split("\\s+");

        if (parts.length >= 4) {
            return parts[3];
        }
        return null;
    }

    private void handleReset(CommandContext context, String target, String kitId) {
        if ("all".equalsIgnoreCase(target)) {
            plugin.getClaimRuleService().resetAll();
            context.sendMessage(MessageUtil.colorize("&aReset kit claims for all players"));
            plugin.getLogger().at(Level.INFO).log("Admin reset all kit claims");
        } else {

            String playerUuid = findPlayerUuid(target);

            if (playerUuid == null) {
                context.sendMessage(MessageUtil.colorize("&cPlayer not found: " + target));
                context.sendMessage(MessageUtil.colorize("&7Tip: Player must be online, or use their UUID"));
                return;
            }

            if (kitId != null) {

                if (plugin.getKitConfig().getKit(kitId) == null) {
                    context.sendMessage(MessageUtil.colorize("&cKit not found: " + kitId));
                    return;
                }
                plugin.getClaimRuleService().resetPlayerKit(playerUuid, kitId);
                context.sendMessage(MessageUtil.colorize("&aReset kit '" + kitId + "' claim for player: " + target));
            } else {

                plugin.getClaimRuleService().resetPlayer(playerUuid);
                context.sendMessage(MessageUtil.colorize("&aReset all kit claims for player: " + target));
            }
        }
    }

    private String findPlayerUuid(String playerName) {
        try {
            com.hypixel.hytale.server.core.universe.Universe universe =
                com.hypixel.hytale.server.core.universe.Universe.get();

            if (universe != null) {
                for (com.hypixel.hytale.server.core.universe.world.World world : universe.getWorlds().values()) {
                    for (com.hypixel.hytale.server.core.universe.PlayerRef ref : world.getPlayerRefs()) {
                        if (ref.getUsername().equalsIgnoreCase(playerName)) {
                            return ref.getUuid().toString();
                        }
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().at(Level.WARNING).log("Error finding player UUID", e);
        }

        return null;
    }
}
