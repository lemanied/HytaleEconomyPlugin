package org.hytalehq.economy.skills.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.ui.SkillsUI;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class SkillsCommand extends AbstractCommand {

    private final SkillsManager plugin;

    public SkillsCommand(SkillsManager plugin) {
        super("skills", "View your skills and levels");
        this.plugin = plugin;
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    @Nullable
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        try {
            SkillsUI ui = new SkillsUI(plugin, context.sender());
            ui.open();
        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to open skills UI", e);
        }

        return CompletableFuture.completedFuture(null);
    }
}
