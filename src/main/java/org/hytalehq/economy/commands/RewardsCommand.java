package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.gui.AchievementsPage;
import org.hytalehq.economy.gui.DailyRewardsPage;
import org.hytalehq.economy.gui.PlaytimeRewardsPage;
import org.hytalehq.economy.gui.RewardsMainMenu;

import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class RewardsCommand extends BaseEconomyCommand {

    public RewardsCommand(String name) {
        super(name, "Access rewards and achievements");
        requirePermission("economy.command.rewards");
    }

    public RewardsCommand() {
        this("rewards");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        String[] args = parseArgs(context, "rewards");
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
                case "daily":
                    new DailyRewardsPage().open(playerRef, store, username, playerName);
                    break;
                case "playtime":
                case "time":
                    new PlaytimeRewardsPage().open(playerRef, store, username, playerName);
                    break;
                case "achievements":
                case "achieve":
                    new AchievementsPage().open(playerRef, store, username, playerName);
                    break;
                case "help":
                    showHelp(context);
                    break;
                default:

                    new RewardsMainMenu().open(playerRef, store, username, playerName);
                    break;
            }
        }, world);
    }

    private void showHelp(CommandContext context) {
        context.sendMessage(Message.raw(""));
        context.sendMessage(Message.raw("Rewards Commands:"));
        context.sendMessage(Message.raw("/rewards - Open the rewards menu"));
        context.sendMessage(Message.raw("/rewards daily - View daily rewards"));
        context.sendMessage(Message.raw("/rewards playtime - View playtime rewards"));
        context.sendMessage(Message.raw("/rewards achievements - View achievements"));
        context.sendMessage(Message.raw("/rewards help - Show this help"));
        context.sendMessage(Message.raw(""));
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
