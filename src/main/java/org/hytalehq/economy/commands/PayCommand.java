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
import org.hytalehq.economy.config.models.CurrencyConfig;
import org.hytalehq.economy.data.PlayerData;
import org.hytalehq.economy.data.PlayerDataManager;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class PayCommand extends BaseEconomyCommand {

    public PayCommand() {
        super("pay", "Pay another player");
        requirePermission("economy.command.pay");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        String[] args = parseArgs(context, "pay");

        if (args.length < 2) {
            context.sendMessage(Message.raw("Usage: /pay <player> <amount>"));
            return CompletableFuture.completedFuture(null);
        }

        String targetName = args[0];
        String amountStr = args[1];

        long amount;
        try {
            amount = Long.parseLong(amountStr.replace(",", ""));
        } catch (NumberFormatException e) {
            context.sendMessage(Message.raw("Invalid amount. Please enter a valid number."));
            return CompletableFuture.completedFuture(null);
        }

        if (amount <= 0) {
            context.sendMessage(Message.raw("Amount must be greater than 0."));
            return CompletableFuture.completedFuture(null);
        }

        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
            return CompletableFuture.completedFuture(null);
        }

        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();

        final long finalAmount = amount;
        return CompletableFuture.runAsync(() -> {
            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (playerRef == null) {
                context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return;
            }

            String senderName = playerRef.getUsername();

            PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
            CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
            String symbol = currency != null ? currency.symbol : "◎";

            PlayerData targetData = pdm.getPlayerByName(targetName);
            if (targetData == null) {
                context.sendMessage(Message.raw("Player '" + targetName + "' not found in this world."));
                return;
            }

            if (targetData.getUsername().equalsIgnoreCase(senderName)) {
                context.sendMessage(Message.raw("You cannot pay yourself."));
                return;
            }

            PlayerData senderData = pdm.getOrCreatePlayer(playerRef.getUuid(), senderName);
            long originalBalance = senderData.getBalance();

            if (originalBalance < finalAmount) {
                String formattedBalance = formatBalance(originalBalance);
                context.sendMessage(Message.raw("Insufficient funds. Your balance: " + symbol + formattedBalance));
                return;
            }

            boolean success = pdm.transfer(senderName, targetData.getUsername(), finalAmount);

            if (success) {

                long newBalanceValue = pdm.getBalance(senderName);

                if (newBalanceValue > originalBalance - finalAmount) {

                    context.sendMessage(Message.raw("Payment error: Transaction may not have completed. Please check your balance."));
                    return;
                }

                String formattedAmount = formatBalance(finalAmount);
                String newBalance = formatBalance(newBalanceValue);

                context.sendMessage(Message.raw("You paid " + symbol + formattedAmount + " to " + targetData.getLastKnownName()));
                context.sendMessage(Message.raw("Your new balance: " + symbol + newBalance));
            } else {

                long currentBalance = pdm.getBalance(senderName);
                if (currentBalance < finalAmount) {
                    context.sendMessage(Message.raw("Insufficient funds. Your balance: " + symbol + formatBalance(currentBalance)));
                } else {
                    context.sendMessage(Message.raw("Payment failed. Please try again."));
                }
            }
        }, world);
    }

    @Override
    protected void handle(CommandContext context) {

    }

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }
}
