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
import org.hytalehq.economy.data.AuctionDataManager;
import org.hytalehq.economy.gui.AuctionBrowsePage;
import org.hytalehq.economy.gui.AuctionMainMenu;
import org.hytalehq.economy.gui.BoughtItemsPage;
import org.hytalehq.economy.gui.CreateListingPage;
import org.hytalehq.economy.gui.MyListingsPage;
import org.hytalehq.economy.util.InventoryHelper;

import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class AuctionHouseCommand extends BaseEconomyCommand {

    public AuctionHouseCommand(String name) {
        super(name, "Access the Auction House");
        requirePermission("economy.command.ah");
    }

    public AuctionHouseCommand() {
        this("ah");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        String[] args = parseArgs(context, "ah");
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
                case "list":

                    handleListCommand(context, playerRef, store, username, playerName, player);
                    break;
                case "sell":
                case "listings":
                case "my":

                    new MyListingsPage().open(playerRef, store, username, playerName, player);
                    break;
                case "browse":
                case "search":

                    new AuctionBrowsePage().open(playerRef, store, username, playerName, player);
                    break;
                case "collect":
                case "bought":
                case "items":

                    new BoughtItemsPage().open(playerRef, store, username, playerName, player);
                    break;
                case "help":
                    showHelp(context);
                    break;
                default:

                    new AuctionMainMenu().open(playerRef, store, username, playerName, player);
                    break;
            }
        }, world);
    }

    private void handleListCommand(CommandContext context, PlayerRef playerRef, Store<EntityStore> store,
                                   String username, String playerName, Player player) {

        AuctionDataManager adm = EconomyPlugin.getInstance().getAuctionManager(store);
        int currentSlots = adm.getPlayerListingCount(username);
        int maxSlots = adm.getMaxAuctionSlots(username);

        if (currentSlots >= maxSlots) {
            playerRef.sendMessage(Message.raw("You have no available auction slots!"));
            playerRef.sendMessage(Message.raw("You are using " + currentSlots + "/" + maxSlots + " slots."));
            playerRef.sendMessage(Message.raw("Remove an existing listing first with /ah my"));
            return;
        }

        InventoryHelper.HeldItemResult heldItem = InventoryHelper.getHeldItem(player);

        if (heldItem == null) {
            playerRef.sendMessage(Message.raw("You must hold an item to list it!"));
            return;
        }

        String itemId = heldItem.itemId;
        String itemName = formatItemName(itemId);
        int quantity = heldItem.quantity;
        String category = categorizeItem(itemId);
        int sourceSlot = heldItem.slot;

        playerRef.sendMessage(Message.raw(""));
        playerRef.sendMessage(Message.raw("Listing: " + itemName + " x" + quantity));
        playerRef.sendMessage(Message.raw(""));

        new CreateListingPage(username, itemId, itemName, quantity, category, sourceSlot)
                .open(playerRef, store, username, playerName, player);
    }

    private String formatItemName(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return "Unknown Item";
        }

        String[] parts = itemId.split("_");
        if (parts.length >= 2) {

            StringBuilder name = new StringBuilder();
            for (int i = parts.length - 1; i >= 0; i--) {
                if (i < parts.length - 1) {
                    name.append(" ");
                }
                String part = parts[i];
                if (!part.isEmpty()) {
                    name.append(Character.toUpperCase(part.charAt(0)));
                    if (part.length() > 1) {
                        name.append(part.substring(1).toLowerCase());
                    }
                }
            }
            return name.toString();
        }

        return Character.toUpperCase(itemId.charAt(0)) + itemId.substring(1).toLowerCase();
    }

    private String categorizeItem(String itemId) {
        if (itemId == null) return "MISC";

        String lower = itemId.toLowerCase();

        if (lower.contains("sword") || lower.contains("bow") || lower.contains("weapon")) {
            return "WEAPONS";
        }
        if (lower.contains("pickaxe") || lower.contains("axe") || lower.contains("shovel") ||
                lower.contains("hoe") || lower.contains("tool")) {
            return "TOOLS";
        }
        if (lower.contains("helmet") || lower.contains("chestplate") || lower.contains("leggings") ||
                lower.contains("boots") || lower.contains("armor")) {
            return "ARMOR";
        }
        if (lower.contains("ore") || lower.contains("ingot") || lower.contains("wood") ||
                lower.contains("stone") || lower.contains("coal") || lower.contains("iron") ||
                lower.contains("gold") || lower.contains("diamond")) {
            return "RESOURCES";
        }
        if (lower.contains("chair") || lower.contains("table") || lower.contains("bed") ||
                lower.contains("lamp") || lower.contains("decoration")) {
            return "FURNITURE";
        }

        return "MISC";
    }

    private void showHelp(CommandContext context) {
        context.sendMessage(Message.raw(""));
        context.sendMessage(Message.raw("Auction House Commands:"));
        context.sendMessage(Message.raw("/ah - Open the main menu"));
        context.sendMessage(Message.raw("/ah list - List item in hand for sale"));
        context.sendMessage(Message.raw("/ah my - View your listings"));
        context.sendMessage(Message.raw("/ah browse - Browse all listings"));
        context.sendMessage(Message.raw("/ah collect - Collect purchased items"));
        context.sendMessage(Message.raw("/ah help - Show this help"));
        context.sendMessage(Message.raw(""));
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
