package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.gui.NametagsAdminPage;
import org.hytalehq.economy.gui.NametagsPage;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class NametagsCommand extends BaseEconomyCommand {

    public NametagsCommand() {
        super("nametags", "Manage your nametags");
        requirePermission("economy.command.nametags");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        String[] args = parseArgs(context, "nametags");
        final String subcommand = args.length > 0 ? args[0].toLowerCase() : "";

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
            String username = playerName.toLowerCase();

            switch (subcommand) {
                case "admin":
                    if (!context.sender().hasPermission("economy.command.nametags.admin")) {
                        context.sendMessage(Message.raw("You don't have permission to use this command."));
                        return;
                    }
                    new NametagsAdminPage().open(playerRef, store, playerUuid, playerName);
                    break;
                case "help":
                    showHelp(context);
                    break;
                default:
                    new NametagsPage().open(playerRef, store, username, playerName);
                    break;
            }
        }, world);
    }

    private void showHelp(CommandContext context) {
        context.sendMessage(Message.raw(""));
        context.sendMessage(Message.raw("Nametags Commands:"));
        context.sendMessage(Message.raw("/nametags - Open your nametags"));
        context.sendMessage(Message.raw("/nametags admin - Admin management panel"));
        context.sendMessage(Message.raw("/nametags help - Show this help"));
        context.sendMessage(Message.raw(""));
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
