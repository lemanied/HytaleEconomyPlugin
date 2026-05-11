package org.hytalehq.economy.kits.ui;

import au.ellie.hyui.builders.*;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.KitDefinition;

import java.util.logging.Level;

public class KitPreviewScreen {

    private final KitsManager plugin;
    private final CommandSender player;
    private final KitDefinition kit;
    private final KitsHomeScreen parentScreen;
    private HyUIPage page;

    public KitPreviewScreen(KitsManager plugin, CommandSender player,
                           KitDefinition kit, KitsHomeScreen parentScreen) {
        this.plugin = plugin;
        this.player = player;
        this.kit = kit;
        this.parentScreen = parentScreen;
        buildUI();
    }

    private void buildUI() {
        try {

            plugin.getLogger().at(Level.INFO).log("Building preview UI for: " + kit.getName());

        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to build preview UI", e);
        }
    }

    private String formatItemId(String itemId) {

        String[] parts = itemId.split(":");
        String name = parts.length > 1 ? parts[1] : itemId;

        return name.replace("_", " ")
            .substring(0, 1).toUpperCase() +
            name.replace("_", " ").substring(1);
    }

    public void open() {

        plugin.getLogger().at(Level.INFO).log("Opening preview screen (TODO: actual HyUI page.show())");
    }

    private void close() {

        plugin.getLogger().at(Level.INFO).log("Closing preview screen (TODO: actual HyUI page.close())");
    }
}
