package org.hytalehq.economy.util;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.command.system.CommandSender;

import java.util.List;
import java.util.UUID;

public class ConsoleCommandHelper {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final CommandSender CONSOLE_SENDER = new CommandSender() {
        @Override public String getDisplayName() { return "EconomyPlugin"; }
        @Override public UUID getUuid() { return new UUID(0, 0); }
        @Override public void sendMessage(Message message) { }
        @Override public boolean hasPermission(String permission) { return true; }
        @Override public boolean hasPermission(String permission, boolean defaultValue) { return true; }
    };

    public static void executeCommands(List<String> commands, String playerName, int quantity) {
        if (commands == null || commands.isEmpty()) return;

        for (String command : commands) {
            String resolved = command
                    .replace("{player}", playerName)
                    .replace("{quantity}", String.valueOf(quantity));

            try {
                CommandManager.get().handleCommand(CONSOLE_SENDER, resolved);
                LOGGER.atInfo().log("Executed store command: " + resolved);
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to execute store command '" + resolved + "': " + e.getMessage());
            }
        }
    }

    public static void executeCommands(List<String> commands, String playerName) {
        executeCommands(commands, playerName, 1);
    }
}
