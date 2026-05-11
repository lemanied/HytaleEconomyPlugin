package org.hytalehq.economy.automessenger.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.protocol.GameMode;
import org.hytalehq.economy.automessenger.config.ConfigManager;
import org.hytalehq.economy.automessenger.model.AnnouncementType;
import org.hytalehq.economy.automessenger.service.BroadcastScheduler;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

public class AutoMessengerCommand extends AbstractAsyncCommand {

    private static final Logger LOGGER = Logger.getLogger(AutoMessengerCommand.class.getName());

    private final ConfigManager configManager;
    private BroadcastScheduler scheduler;
    private boolean enabled;

    public AutoMessengerCommand(ConfigManager configManager, BroadcastScheduler scheduler) {
        super("automessenger", "Control the auto-messenger broadcast system");
        this.configManager = configManager;
        this.scheduler = scheduler;
        this.enabled = true;
        this.setPermissionGroup(GameMode.Adventure);
        this.setAllowsExtraArguments(true);
        requirePermission("economy.command.automessenger");
    }

    public void setScheduler(BroadcastScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        return CompletableFuture.runAsync(() -> handle(context));
    }

    private void handle(CommandContext context) {
        String[] args = parseArgs(context);

        if (args.length == 0) {
            handleHelp(context);
            return;
        }

        String subcommand = args[0].toLowerCase();

        switch (subcommand) {
            case "reload":
                handleReload(context);
                break;
            case "toggle":
                handleToggle(context);
                break;
            case "broadcast":
                if (args.length < 2) {
                    context.sendMessage(Message.raw("Usage: /automessenger broadcast <type>"));
                    context.sendMessage(Message.raw("Types: discord, store, vote, custom"));
                } else {
                    handleBroadcast(context, args[1]);
                }
                break;
            case "status":
                handleStatus(context);
                break;
            case "help":
            default:
                handleHelp(context);
                break;
        }
    }

    private String[] parseArgs(CommandContext ctx) {
        String input = ctx.getInputString();
        if (input == null || input.trim().isEmpty()) {
            return new String[0];
        }

        String[] allArgs = input.trim().split("\\s+");

        if (allArgs.length > 0 && allArgs[0].equalsIgnoreCase("automessenger")) {
            if (allArgs.length == 1) {
                return new String[0];
            }
            String[] args = new String[allArgs.length - 1];
            System.arraycopy(allArgs, 1, args, 0, allArgs.length - 1);
            return args;
        }

        return allArgs;
    }

    private void handleReload(CommandContext context) {
        try {
            configManager.reload();
            context.sendMessage(Message.raw("[Auto-Messenger] Configuration reloaded successfully!"));
            LOGGER.info("Configuration reloaded by " + getSenderName(context));
        } catch (Exception e) {
            context.sendMessage(Message.raw("[Auto-Messenger] Failed to reload configuration: " + e.getMessage()));
            LOGGER.severe("Failed to reload configuration: " + e.getMessage());
        }
    }

    private void handleToggle(CommandContext context) {
        if (scheduler == null) {
            context.sendMessage(Message.raw("[Auto-Messenger] Scheduler not yet initialized. Please wait a moment and try again."));
            return;
        }

        enabled = !enabled;

        if (enabled) {
            if (!scheduler.isRunning()) {
                scheduler.start();
            } else if (scheduler.isPaused()) {
                scheduler.resume();
            }
            context.sendMessage(Message.raw("[Auto-Messenger] Broadcasting enabled!"));
            LOGGER.info("Broadcasting enabled by " + getSenderName(context));
        } else {
            if (scheduler.isRunning()) {
                scheduler.pause();
            }
            context.sendMessage(Message.raw("[Auto-Messenger] Broadcasting disabled!"));
            LOGGER.info("Broadcasting disabled by " + getSenderName(context));
        }
    }

    private void handleBroadcast(CommandContext context, String typeStr) {
        if (scheduler == null) {
            context.sendMessage(Message.raw("[Auto-Messenger] Scheduler not yet initialized. Please wait a moment and try again."));
            return;
        }

        try {
            AnnouncementType type = AnnouncementType.fromKey(typeStr.toLowerCase());

            if (type == null) {
                context.sendMessage(Message.raw("[Auto-Messenger] Unknown announcement type: " + typeStr));
                context.sendMessage(Message.raw("Valid types: discord, store, vote, custom"));
                return;
            }

            scheduler.broadcastNow(type);
            context.sendMessage(Message.raw("[Auto-Messenger] Broadcasting " + type.getKey() + " announcement..."));
            LOGGER.info("Manual broadcast triggered by " + getSenderName(context) + " for type: " + type.getKey());

        } catch (Exception e) {
            context.sendMessage(Message.raw("[Auto-Messenger] Failed to broadcast: " + e.getMessage()));
            LOGGER.severe("Failed to execute manual broadcast: " + e.getMessage());
        }
    }

    private void handleStatus(CommandContext context) {
        context.sendMessage(Message.raw("=== Auto-Messenger Status ==="));
        context.sendMessage(Message.raw("Enabled: " + (enabled ? "Yes" : "No")));

        if (scheduler == null) {
            context.sendMessage(Message.raw("Scheduler: Initializing..."));
            context.sendMessage(Message.raw("Status: Waiting for world to load"));
        } else {
            context.sendMessage(Message.raw("Scheduler Running: " + (scheduler.isRunning() ? "Yes" : "No")));
            context.sendMessage(Message.raw("Scheduler Paused: " + (scheduler.isPaused() ? "Yes" : "No")));

            long nextBroadcast = scheduler.getNextBroadcastTime();
            if (nextBroadcast > 0) {
                long secondsUntil = (nextBroadcast - System.currentTimeMillis()) / 1000;
                context.sendMessage(Message.raw("Next Broadcast: " + secondsUntil + " seconds"));
            } else {
                context.sendMessage(Message.raw("Next Broadcast: Not scheduled"));
            }
        }

        var enabledTypes = configManager.getAnnouncements().entrySet().stream()
                .filter(e -> e.getValue().isValid())
                .map(e -> e.getKey().getKey())
                .toArray(String[]::new);

        context.sendMessage(Message.raw("Enabled Types: " + String.join(", ", enabledTypes)));
    }

    private void handleHelp(CommandContext context) {
        context.sendMessage(Message.raw("=== Auto-Messenger Commands ==="));
        context.sendMessage(Message.raw("/automessenger reload - Reload configuration"));
        context.sendMessage(Message.raw("/automessenger toggle - Enable/disable broadcasting"));
        context.sendMessage(Message.raw("/automessenger broadcast <type> - Trigger announcement"));
        context.sendMessage(Message.raw("/automessenger status - Show plugin status"));
        context.sendMessage(Message.raw("/automessenger help - Show this help"));
    }

    private String getSenderName(CommandContext context) {
        var sender = context.sender();
        if (sender instanceof Player player) {
            try {
                var ref = player.getReference();
                if (ref != null && ref.isValid()) {
                    var store = ref.getStore();
                    var playerRef = store.getComponent(ref, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
                    if (playerRef != null) {
                        return playerRef.getUsername();
                    }
                }
            } catch (Exception e) {
                LOGGER.warning("Failed to get player name: " + e.getMessage());
            }
            return "Player";
        }
        return "Console";
    }
}
