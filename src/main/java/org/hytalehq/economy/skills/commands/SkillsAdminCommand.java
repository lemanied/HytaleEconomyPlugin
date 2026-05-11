package org.hytalehq.economy.skills.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.util.MessageUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class SkillsAdminCommand extends AbstractCommand {

    private final SkillsManager plugin;

    public SkillsAdminCommand(SkillsManager plugin) {
        super("skillsadmin", "Admin commands for skills system");
        this.plugin = plugin;
    }

    @Override
    public boolean canGeneratePermission() {
        return true;
    }

    @Override
    @Nullable
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        try {
            sendHelp(context);
        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Error in skillsadmin command", e);
        }

        return CompletableFuture.completedFuture(null);
    }

    private void sendHelp(CommandContext context) {
        context.sender().sendMessage(MessageUtil.colorize("&e&l=== Skills Admin Commands ==="));
        context.sender().sendMessage(MessageUtil.colorize("&7/skillsadmin give <player> <skill> <xp> &f- Give XP"));
        context.sender().sendMessage(MessageUtil.colorize("&7/skillsadmin set <player> <skill> <level> &f- Set level"));
        context.sender().sendMessage(MessageUtil.colorize("&7/skillsadmin reset <player> &f- Reset all skills"));
        context.sender().sendMessage(MessageUtil.colorize("&7/skillsadmin reload &f- Reload configuration"));
        context.sender().sendMessage(MessageUtil.colorize("&7"));
        context.sender().sendMessage(MessageUtil.colorize("&7Skills: combat, mining, woodcutting, farming, fishing, crafting"));
        context.sender().sendMessage(MessageUtil.colorize("&cNote: Full command parsing coming soon!"));
    }
}
