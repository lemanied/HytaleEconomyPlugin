package org.hytalehq.economy.kits.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.ui.KitsHomeScreen;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class KitMenuCommand extends AbstractCommand {

    private final KitsManager plugin;

    public KitMenuCommand(KitsManager plugin) {
        super("kitmenu", "Open the kits menu");
        this.plugin = plugin;
        plugin.getLogger().at(Level.INFO).log("[KitMenuCommand] Constructor called");
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    @Nullable
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        plugin.getLogger().at(Level.INFO).log("[KitMenuCommand] Opening UI for: " + context.sender());

        try {
            KitsHomeScreen screen = new KitsHomeScreen(plugin, context.sender());
            screen.open();
        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to open kit menu", e);
        }

        return CompletableFuture.completedFuture(null);
    }
}
