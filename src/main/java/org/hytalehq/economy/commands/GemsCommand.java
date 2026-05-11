package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.PremiumCurrencyConfig;
import org.hytalehq.economy.data.GlobalPlayerData;
import org.hytalehq.economy.data.GlobalPlayerDataManager;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class GemsCommand extends BaseEconomyCommand {

    public GemsCommand() {
        super("gems", "View or manage premium currency");
        requirePermission("economy.command.gems");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        String[] args = parseArgs(context, "gems");

        PremiumCurrencyConfig config = EconomyPlugin.getInstance()
            .getConfigManager().getConfig().premiumCurrency;

        if (config == null || !config.enabled) {
            context.sendMessage(Message.raw("Premium currency is not enabled."));
            return CompletableFuture.completedFuture(null);
        }

        var sender = context.sender();

        if (!(sender instanceof Player)) {
            return handleConsoleCommand(context, args, config);
        }

        Player player = (Player) sender;
        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
            return CompletableFuture.completedFuture(null);
        }

        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();

        return CompletableFuture.runAsync(() -> {
            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (playerRef == null) {
                context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return;
            }

            String username = playerRef.getUsername();
            GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();

            if (gpdm == null) {
                context.sendMessage(Message.raw("Premium currency system is not available."));
                return;
            }

            gpdm.getOrCreatePlayer(playerRef.getUuid(), username);

            if (args.length == 0) {

                showBalance(context, username, config, gpdm, true);
            } else if (args[0].equalsIgnoreCase("top")) {

                showLeaderboard(context, config, gpdm);
            } else if (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("remove")) {

                if (!context.sender().hasPermission("economy.command.gems.admin")) {
                    context.sendMessage(Message.raw("You don't have permission to use this command."));
                    return;
                }
                handleAdminCommand(context, args, config, gpdm);
            } else if (args[0].equalsIgnoreCase("help")) {
                showHelp(context, config, context.sender().hasPermission("economy.command.gems.admin"));
            } else {

                String targetName = args[0];
                GlobalPlayerData targetData = gpdm.getPlayer(targetName);
                if (targetData == null) {
                    context.sendMessage(Message.raw("Player '" + targetName + "' not found."));
                } else {
                    showBalance(context, targetData.getUsername(), config, gpdm, false);
                }
            }
        }, world);
    }

    private CompletableFuture<Void> handleConsoleCommand(CommandContext context, String[] args, PremiumCurrencyConfig config) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();

        if (gpdm == null) {
            context.sendMessage(Message.raw("Premium currency system is not available."));
            return CompletableFuture.completedFuture(null);
        }

        if (args.length == 0) {
            showHelp(context, config, true);
            return CompletableFuture.completedFuture(null);
        }

        if (args[0].equalsIgnoreCase("top")) {
            showLeaderboard(context, config, gpdm);
        } else if (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("remove")) {
            handleAdminCommand(context, args, config, gpdm);
        } else {

            String targetName = args[0];
            GlobalPlayerData targetData = gpdm.getPlayer(targetName);
            if (targetData == null) {
                context.sendMessage(Message.raw("Player '" + targetName + "' not found."));
            } else {
                showBalance(context, targetData.getUsername(), config, gpdm, false);
            }
        }

        return CompletableFuture.completedFuture(null);
    }

    private void showBalance(CommandContext context, String username, PremiumCurrencyConfig config,
                             GlobalPlayerDataManager gpdm, boolean isOwnBalance) {
        GlobalPlayerData data = gpdm.getPlayer(username);
        if (data == null) {
            context.sendMessage(Message.raw("Player not found."));
            return;
        }

        String displayName = data.getLastKnownName() != null ? data.getLastKnownName() : username;
        long balance = data.getPremiumBalance();

        if (isOwnBalance) {
            context.sendMessage(Message.raw("--- Your " + config.name + " ---"));
        } else {
            context.sendMessage(Message.raw("--- " + displayName + "'s " + config.name + " ---"));
        }
        context.sendMessage(Message.raw("Balance: " + config.formatAmount(balance)));
    }

    private void showLeaderboard(CommandContext context, PremiumCurrencyConfig config, GlobalPlayerDataManager gpdm) {
        List<GlobalPlayerData> topPlayers = gpdm.getTopPremiumBalances(10);

        context.sendMessage(Message.raw("--- Top " + config.name + " Holders ---"));
        if (topPlayers.isEmpty()) {
            context.sendMessage(Message.raw("No players found."));
            return;
        }

        int rank = 1;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        for (GlobalPlayerData data : topPlayers) {
            String displayName = data.getLastKnownName() != null ? data.getLastKnownName() : data.getUsername();
            context.sendMessage(Message.raw(rank + ". " + displayName + ": " + nf.format(data.getPremiumBalance()) + " " + config.namePlural));
            rank++;
        }
    }

    private void handleAdminCommand(CommandContext context, String[] args, PremiumCurrencyConfig config, GlobalPlayerDataManager gpdm) {
        if (args.length < 3) {
            context.sendMessage(Message.raw("Usage: /gems " + args[0] + " <player> <amount>"));
            return;
        }

        String action = args[0].toLowerCase();
        String targetName = args[1];
        long amount;

        try {
            amount = Long.parseLong(args[2]);
            if (amount < 0) {
                context.sendMessage(Message.raw("Amount must be non-negative."));
                return;
            }
        } catch (NumberFormatException e) {
            context.sendMessage(Message.raw("Invalid amount: " + args[2]));
            return;
        }

        GlobalPlayerData targetData = gpdm.getOrCreatePlayer(targetName);
        String displayName = targetData.getLastKnownName() != null ? targetData.getLastKnownName() : targetName;

        switch (action) {
            case "set":
                gpdm.setPremiumBalance(targetName, amount);
                context.sendMessage(Message.raw("Set " + displayName + "'s " + config.name + " balance to " + config.formatAmount(amount)));
                break;

            case "add":
                gpdm.addPremiumBalance(targetName, amount);
                long newBalanceAdd = gpdm.getPremiumBalance(targetName);
                context.sendMessage(Message.raw("Added " + config.formatAmount(amount) + " to " + displayName + ". New balance: " + config.formatAmount(newBalanceAdd)));
                break;

            case "remove":
                if (!gpdm.hasPremiumBalance(targetName, amount)) {
                    context.sendMessage(Message.raw(displayName + " doesn't have enough " + config.namePlural + ". Current balance: " + config.formatAmount(gpdm.getPremiumBalance(targetName))));
                    return;
                }
                gpdm.removePremiumBalance(targetName, amount);
                long newBalanceRemove = gpdm.getPremiumBalance(targetName);
                context.sendMessage(Message.raw("Removed " + config.formatAmount(amount) + " from " + displayName + ". New balance: " + config.formatAmount(newBalanceRemove)));
                break;

            default:
                context.sendMessage(Message.raw("Unknown action: " + action));
        }
    }

    private void showHelp(CommandContext context, PremiumCurrencyConfig config, boolean isAdmin) {
        context.sendMessage(Message.raw("--- " + config.name + " Commands ---"));
        context.sendMessage(Message.raw("/gems - View your " + config.name + " balance"));
        context.sendMessage(Message.raw("/gems <player> - View another player's balance"));
        context.sendMessage(Message.raw("/gems top - View top " + config.name + " holders"));

        if (isAdmin) {
            context.sendMessage(Message.raw(""));
            context.sendMessage(Message.raw("Admin Commands:"));
            context.sendMessage(Message.raw("/gems set <player> <amount> - Set balance"));
            context.sendMessage(Message.raw("/gems add <player> <amount> - Add " + config.namePlural));
            context.sendMessage(Message.raw("/gems remove <player> <amount> - Remove " + config.namePlural));
        }
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
