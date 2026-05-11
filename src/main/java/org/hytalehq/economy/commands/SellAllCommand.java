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
import org.hytalehq.economy.data.PlayerDataManager;
import org.hytalehq.economy.data.ShopDataManager;
import org.hytalehq.economy.util.InventoryHelper;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class SellAllCommand extends BaseEconomyCommand {

    public SellAllCommand() {
        super("sellall", "Sell all sellable items from your inventory");
        requirePermission("economy.command.sellall");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        if (!ShopDataManager.getInstance().isEnabled()) {
            context.sendMessage(Message.raw("The shop is currently disabled."));
            return CompletableFuture.completedFuture(null);
        }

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

            UUID playerUuid = playerRef.getUuid();
            String playerName = playerRef.getUsername();

            CurrencyConfig currency = EconomyPlugin.getInstance().getConfigManager().getConfig().currency;
            String currencySymbol = currency != null ? currency.symbol : "";

            List<InventoryHelper.InventoryItem> items = InventoryHelper.getInventoryItems(player);

            Map<String, Long> sellPrices = ShopDataManager.getInstance().getSellableItems();

            long totalEarned = 0;
            int itemTypesSold = 0;
            int totalItemsSold = 0;

            Map<String, Integer> itemCounts = new HashMap<>();
            for (InventoryHelper.InventoryItem item : items) {
                if (sellPrices.containsKey(item.itemId)) {
                    itemCounts.merge(item.itemId, item.quantity, Integer::sum);
                }
            }

            for (Map.Entry<String, Integer> entry : itemCounts.entrySet()) {
                String itemId = entry.getKey();
                int quantity = entry.getValue();
                long sellPrice = sellPrices.get(itemId);

                if (InventoryHelper.removeItemFromInventory(player, itemId, quantity)) {
                    long earned = sellPrice * quantity;
                    totalEarned += earned;
                    totalItemsSold += quantity;
                    itemTypesSold++;
                }
            }

            if (totalEarned > 0) {
                PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
                pdm.addBalance(playerUuid, playerName, totalEarned);
                playerRef.sendMessage(Message.raw("Sold " + totalItemsSold + " items (" + itemTypesSold + " types) for " + currencySymbol + formatBalance(totalEarned)));
            } else {
                playerRef.sendMessage(Message.raw("No sellable items in your inventory."));
            }
        }, world);
    }

    private String formatBalance(long balance) {
        return NumberFormat.getNumberInstance(Locale.US).format(balance);
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
