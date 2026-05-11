package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.CurrencyConfig;
import org.hytalehq.economy.data.PlayerData;
import org.hytalehq.economy.data.PlayerDataManager;
import org.hytalehq.economy.data.RankDataManager;
import org.hytalehq.economy.util.PrefixHelper;

import java.text.NumberFormat;
import java.util.Locale;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class EcoCommand extends BaseEconomyCommand {

    public EcoCommand() {
        super("eco", "Admin economy commands");
        requirePermission("economy.command.eco");
    }

    @Override
    protected void handle(CommandContext context) {

        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command must be run by a player in-game."));
            return;
        }

        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
            return;
        }

        Store<EntityStore> store = ref.getStore();

        String[] args = parseArgs(context, "eco");

        if (args.length == 0) {
            sendHelp(context);
            return;
        }

        String action = args[0].toLowerCase();

        if (action.equals("help")) {
            sendHelp(context);
            return;
        }

        if (action.equals("reload")) {
            handleReload(context);
            return;
        }

        if (action.equals("reset")) {
            if (args.length < 2) {
                context.sendMessage(Message.raw("Usage: /eco reset <player>"));
                return;
            }
            handleReset(context, store, args[1]);
            return;
        }

        if (action.equals("setrank")) {
            if (args.length < 3) {
                context.sendMessage(Message.raw("Usage: /eco setrank <player> <rank>"));
                context.sendMessage(Message.raw("Available ranks: default, vip, premium, admin"));
                return;
            }
            handleSetRank(context, args[1], args[2]);
            return;
        }

        if (args.length < 3) {
            context.sendMessage(Message.raw("Usage: /eco <set|add|remove> <player> <amount>"));
            return;
        }

        String targetName = args[1];
        String amountStr = args[2];

        long amount;
        try {
            amount = Long.parseLong(amountStr.replace(",", ""));
        } catch (NumberFormatException e) {
            context.sendMessage(Message.raw("Invalid amount. Please enter a valid number."));
            return;
        }

        if (amount < 0) {
            context.sendMessage(Message.raw("Amount cannot be negative."));
            return;
        }

        CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
        String symbol = currency != null ? currency.symbol : "◎";

        PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);

        switch (action) {
            case "set":

                pdm.setBalance(targetName, amount);

                String formattedAmount = formatBalance(amount);
                context.sendMessage(Message.raw("Set " + targetName + "'s balance to " + symbol + formattedAmount));
                break;

            case "add":
            case "give":

                pdm.addBalance(targetName, amount);

                String formattedAdd = formatBalance(amount);
                long newBalanceAdd = pdm.getBalance(targetName);
                context.sendMessage(Message.raw("Added " + symbol + formattedAdd + " to " + targetName + "'s balance"));
                context.sendMessage(Message.raw("New balance: " + symbol + formatBalance(newBalanceAdd)));
                break;

            case "remove":
            case "take":

                PlayerData targetData = pdm.getPlayer(targetName);
                if (targetData == null) {
                    context.sendMessage(Message.raw("Player '" + targetName + "' not found."));
                    return;
                }

                long currentBalance = targetData.getBalance();
                if (amount > currentBalance) {
                    context.sendMessage(Message.raw("Player only has " + symbol + formatBalance(currentBalance) +
                            ". Removing all."));
                    amount = currentBalance;
                }

                pdm.removeBalance(targetName, amount);
                String formattedRemove = formatBalance(amount);
                long newBalanceRemove = pdm.getBalance(targetName);
                context.sendMessage(Message.raw("Removed " + symbol + formattedRemove + " from " + targetName + "'s balance"));
                context.sendMessage(Message.raw("New balance: " + symbol + formatBalance(newBalanceRemove)));
                break;

            default:
                context.sendMessage(Message.raw("Unknown action. Use /eco help for commands."));
                break;
        }
    }

    private void handleReset(CommandContext context, Store<EntityStore> store, String targetName) {

        PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);

        PlayerData targetData = pdm.getPlayer(targetName);
        if (targetData == null) {
            context.sendMessage(Message.raw("Player '" + targetName + "' not found."));
            return;
        }

        pdm.setBalance(targetName, 0);
        context.sendMessage(Message.raw("Reset " + targetName + "'s balance to 0"));
    }

    private void handleSetRank(CommandContext context, String targetName, String rank) {

        var ranks = EconomyPlugin.getInstance().getConfigManager().getConfig().ranks;
        if (!ranks.containsKey(rank.toLowerCase())) {
            context.sendMessage(Message.raw("Unknown rank: " + rank));
            context.sendMessage(Message.raw("Available ranks: " + String.join(", ", ranks.keySet())));
            return;
        }

        RankDataManager rdm = EconomyPlugin.getInstance().getRankDataManager();
        rdm.setRank(targetName, rank.toLowerCase());

        PrefixHelper.applyPrefix(targetName);

        context.sendMessage(Message.raw("Set " + targetName + "'s rank to " + rank.toLowerCase() + " (server-wide)"));
    }

    private void handleReload(CommandContext context) {
        context.sendMessage(Message.raw("Reloading Economy plugin configurations..."));

        EconomyPlugin plugin = EconomyPlugin.getInstance();
        plugin.reloadAll();

        context.sendMessage(Message.raw("- config.json"));
        context.sendMessage(Message.raw("- shop.json"));
        context.sendMessage(Message.raw("- ranks.json"));
        context.sendMessage(Message.raw("- dailyrewards.json"));
        context.sendMessage(Message.raw("- playtimerewards.json"));
        context.sendMessage(Message.raw("- achievements.json"));
        context.sendMessage(Message.raw("- store_ranks.json"));
        context.sendMessage(Message.raw("- lootcrates.json"));
        context.sendMessage(Message.raw("- cosmetics.json"));
        context.sendMessage(Message.raw("- nametags.json"));
        context.sendMessage(Message.raw("- kits.json"));
        context.sendMessage(Message.raw("- auto-messenger"));
        context.sendMessage(Message.raw("All configurations reloaded successfully!"));
    }

    private void sendHelp(CommandContext context) {
        context.sendMessage(Message.raw("=== Economy Admin Commands ==="));
        context.sendMessage(Message.raw("/eco set <player> <amount> - Set player's balance"));
        context.sendMessage(Message.raw("/eco add <player> <amount> - Add to balance"));
        context.sendMessage(Message.raw("/eco remove <player> <amount> - Remove from balance"));
        context.sendMessage(Message.raw("/eco reset <player> - Reset balance to 0"));
        context.sendMessage(Message.raw("/eco setrank <player> <rank> - Set player's rank"));
        context.sendMessage(Message.raw("/eco reload - Reload all configurations"));
        context.sendMessage(Message.raw("/eco help - Show this help"));
    }

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }
}
