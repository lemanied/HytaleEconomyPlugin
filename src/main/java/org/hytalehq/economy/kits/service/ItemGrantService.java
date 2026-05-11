package org.hytalehq.economy.kits.service;

import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.KitDefinition;

import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public class ItemGrantService {

    private final KitsManager plugin;

    public ItemGrantService(KitsManager plugin) {
        this.plugin = plugin;
    }

    public boolean grantItems(CommandSender sender, List<KitDefinition.KitItem> items) {

        UUID playerUuid = sender.getUuid();

        plugin.getLogger().at(Level.INFO).log("Granting " + items.size() + " items to player " + playerUuid);

        try {
            for (KitDefinition.KitItem item : items) {
                grantItem(playerUuid, item.getItemId(), item.getAmount());
            }
            return true;
        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to grant items", e);
            return false;
        }
    }

    private void grantItem(UUID playerUuid, String material, int amount) {

        Universe universe = Universe.get();
        if (universe != null) {
            for (World world : universe.getWorlds().values()) {
                for (PlayerRef ref : world.getPlayerRefs()) {
                    if (ref.getUuid().equals(playerUuid)) {
                        final PlayerRef foundRef = ref;
                        world.execute(() -> {
                            Player player = getPlayerComponent(foundRef);
                            if (player != null) {
                                Inventory inventory = player.getInventory();
                                if (inventory != null) {
                                    try {

                                        ItemStack itemStack = new ItemStack(material, amount);

                                        ItemContainer container = inventory.getCombinedHotbarFirst();
                                        ItemStackTransaction transaction = container.addItemStack(itemStack);

                                        if (transaction.succeeded()) {
                                            player.sendInventory();
                                            plugin.getLogger().at(Level.INFO).log(
                                                "Gave " + amount + "x " + material + " to player " + playerUuid
                                            );
                                        } else {
                                            plugin.getLogger().at(Level.WARNING).log(
                                                "Failed to add item to inventory for " + material + " - transaction failed"
                                            );
                                        }
                                    } catch (Exception e) {
                                        plugin.getLogger().at(Level.WARNING).log(
                                            "Error giving item " + material + " to player", e
                                        );
                                    }
                                }
                            }
                        });
                        return;
                    }
                }
            }
        }

        plugin.getLogger().at(Level.WARNING).log(
            "Failed to give item " + material + " to player " + playerUuid + " - player not found in any world"
        );
    }

    private Player getPlayerComponent(PlayerRef playerRef) {
        Ref<EntityStore> entityRef = playerRef.getReference();
        if (entityRef == null) {
            return null;
        }

        Store<EntityStore> store = entityRef.getStore();
        return store.getComponent(entityRef, Player.getComponentType());
    }
}
