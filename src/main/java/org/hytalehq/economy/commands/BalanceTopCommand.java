package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.CurrencyConfig;
import org.hytalehq.economy.data.PlayerData;
import org.hytalehq.economy.data.PlayerDataManager;

import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class BalanceTopCommand extends BaseEconomyCommand {

    private static final int DEFAULT_TOP_COUNT = 20;

    public BalanceTopCommand() {
        super("baltop", "View the top balances");
        requirePermission("economy.command.baltop");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {

        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
            return CompletableFuture.completedFuture(null);
        }

        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();
        String[] args = parseArgs(context, "baltop");

        return CompletableFuture.runAsync(() -> {

            PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
            CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
            String symbol = currency != null ? currency.symbol : "◎";

            int page = 1;
            if (args.length > 0) {
                try {
                    page = Integer.parseInt(args[0]);
                    if (page < 1) page = 1;
                } catch (NumberFormatException e) {
                    context.sendMessage(Message.raw("Invalid page number."));
                    return;
                }
            }

            List<PlayerData> allPlayers = pdm.getAllPlayersFromDisk();

            if (allPlayers.isEmpty()) {
                context.sendMessage(Message.raw("No player data found."));
                return;
            }

            allPlayers.sort(Comparator.comparingLong(PlayerData::getBalance).reversed());

            int totalPlayers = allPlayers.size();
            int totalPages = (int) Math.ceil((double) totalPlayers / DEFAULT_TOP_COUNT);

            int startIndex = (page - 1) * DEFAULT_TOP_COUNT;
            int endIndex = Math.min(startIndex + DEFAULT_TOP_COUNT, totalPlayers);

            if (startIndex >= totalPlayers) {
                context.sendMessage(Message.raw("No more players to display."));
                return;
            }

            context.sendMessage(Message.raw("=== Balance Top (Page " + page + "/" + Math.max(1, totalPages) + ") ==="));

            for (int i = startIndex; i < endIndex; i++) {
                PlayerData player_data = allPlayers.get(i);
                int rank = i + 1;
                String formattedBalance = formatBalance(player_data.getBalance());

                context.sendMessage(Message.raw(
                        rank + ". " + player_data.getLastKnownName() +
                        " - " + symbol + formattedBalance
                ));
            }

            if (page < totalPages) {
                context.sendMessage(Message.raw("Use /baltop " + (page + 1) + " to see more."));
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
