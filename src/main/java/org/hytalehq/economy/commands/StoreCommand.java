package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.gui.StoreCosmeticsPage;
import org.hytalehq.economy.gui.StoreLootcratesPage;
import org.hytalehq.economy.gui.StoreMainMenu;
import org.hytalehq.economy.gui.StoreRanksPage;

import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class StoreCommand extends BaseEconomyCommand {

    public StoreCommand() {
        super("store", "Access the premium store");
        requirePermission("economy.command.store");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        String[] args = parseArgs(context, "store");
        String subcommand = args.length > 0 ? args[0].toLowerCase() : "";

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

            final String playerName = playerRef.getUsername();
            final String username = playerName.toLowerCase();

            switch (subcommand) {
                case "ranks":
                case "rank":
                    new StoreRanksPage().open(playerRef, store, username, playerName);
                    break;
                case "cosmetics":
                case "cosmetic":
                    new StoreCosmeticsPage().open(playerRef, store, username, playerName);
                    break;
                case "keys":
                case "key":
                case "lootcrates":
                case "crates":
                    new StoreLootcratesPage().open(playerRef, store, username, playerName);
                    break;
                case "help":
                    showHelp(context);
                    break;
                default:
                    new StoreMainMenu().open(playerRef, store, username, playerName);
                    break;
            }
        }, world);
    }

    private void showHelp(CommandContext context) {
        context.sendMessage(Message.raw(""));
        context.sendMessage(Message.raw("Store Commands:"));
        context.sendMessage(Message.raw("/store - Open the premium store"));
        context.sendMessage(Message.raw("/store ranks - View rank upgrades"));
        context.sendMessage(Message.raw("/store cosmetics - View cosmetic items"));
        context.sendMessage(Message.raw("/store keys - View lootcrate keys"));
        context.sendMessage(Message.raw("/store help - Show this help"));
        context.sendMessage(Message.raw(""));
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
