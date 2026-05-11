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
import org.hytalehq.economy.data.RankDataManager;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class BalanceCommand extends BaseEconomyCommand {

    public BalanceCommand() {
        super("bal", "Check your balance or another player's balance");
        requirePermission("economy.command.bal");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        String[] args = parseArgs(context, "bal");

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

        if (args.length > 0) {
            String targetName = args[0];
            return CompletableFuture.runAsync(() -> {

                PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
                CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
                String symbol = currency != null ? currency.symbol : "◎";

                PlayerData targetData = pdm.getPlayer(targetName);
                if (targetData == null) {
                    context.sendMessage(Message.raw("Player '" + targetName + "' not found."));
                    return;
                }

                long balance = pdm.loadBalanceFromDisk(targetData.getUsername());
                String formattedBalance = formatBalance(balance);
                context.sendMessage(Message.raw("--- " + targetData.getLastKnownName() + "'s Balance ---"));
                context.sendMessage(Message.raw("Balance: " + symbol + formattedBalance));
            }, world);
        }

        return CompletableFuture.runAsync(() -> {
            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (playerRef == null) {
                context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return;
            }

            String name = playerRef.getUsername();

            PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
            CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
            String symbol = currency != null ? currency.symbol : "◎";

            pdm.getOrCreatePlayer(playerRef.getUuid(), name);

            long balance = pdm.loadBalanceFromDisk(name);
            String formattedBalance = formatBalance(balance);

            context.sendMessage(Message.raw("--- Your Balance ---"));
            context.sendMessage(Message.raw("Balance: " + symbol + formattedBalance));

            String rank = RankDataManager.getInstance().getRank(name);
            context.sendMessage(Message.raw("Rank: " + rank));
        }, world);
    }

    @Override
    protected void handle(CommandContext context) {

    }

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }
}
