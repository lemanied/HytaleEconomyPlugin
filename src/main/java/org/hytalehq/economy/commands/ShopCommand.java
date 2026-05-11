package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.ShopDataManager;
import org.hytalehq.economy.gui.ShopAdminPage;
import org.hytalehq.economy.gui.ShopMainMenu;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class ShopCommand extends BaseEconomyCommand {

    public ShopCommand() {
        super("shop", "Access the shop");
        requirePermission("economy.command.shop");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        String[] args = parseArgs(context, "shop");

        String[] tempArgs = parseArgs(context, "shop");
        boolean isAdmin = tempArgs.length > 0 && tempArgs[0].equalsIgnoreCase("admin");
        if (!isAdmin && !ShopDataManager.getInstance().isEnabled()) {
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

        final String subcommand = args.length > 0 ? args[0].toLowerCase() : "";

        return CompletableFuture.runAsync(() -> {
            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (playerRef == null) {
                context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return;
            }

            UUID playerUuid = playerRef.getUuid();
            String playerName = playerRef.getUsername();

            switch (subcommand) {
                case "admin":
                    if (!context.sender().hasPermission("economy.command.shop.admin")) {
                        context.sendMessage(Message.raw("You don't have permission to use this command."));
                        return;
                    }
                    new ShopAdminPage().open(playerRef, store, playerUuid, playerName, player);
                    break;
                case "sell":
                    new org.hytalehq.economy.gui.ShopSellPage().open(playerRef, store, playerUuid, playerName, player);
                    break;
                default:
                    new ShopMainMenu().open(playerRef, store, playerUuid, playerName, player);
                    break;
            }
        }, world);
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
