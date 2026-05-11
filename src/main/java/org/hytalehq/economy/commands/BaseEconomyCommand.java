package org.hytalehq.economy.commands;

import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.protocol.GameMode;

import java.util.concurrent.CompletableFuture;

public abstract class BaseEconomyCommand extends AbstractAsyncCommand {

    protected BaseEconomyCommand(String name, String description) {
        super(name, description);
        this.setPermissionGroup(GameMode.Adventure);
        this.setAllowsExtraArguments(true);
    }

    protected String[] parseArgs(CommandContext ctx, String commandName) {
        String input = ctx.getInputString();
        if (input == null || input.trim().isEmpty()) {
            return new String[0];
        }

        String[] allArgs = input.trim().split("\\s+");

        if (allArgs.length > 0 && allArgs[0].equalsIgnoreCase(commandName)) {
            if (allArgs.length == 1) {
                return new String[0];
            }
            String[] args = new String[allArgs.length - 1];
            System.arraycopy(allArgs, 1, args, 0, allArgs.length - 1);
            return args;
        }

        return allArgs;
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        return CompletableFuture.runAsync(() -> handle(context));
    }

    protected abstract void handle(CommandContext context);
}
