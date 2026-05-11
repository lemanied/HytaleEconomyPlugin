package org.hytalehq.economy.automessenger;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.automessenger.command.AutoMessengerCommand;
import org.hytalehq.economy.automessenger.config.ConfigManager;
import org.hytalehq.economy.automessenger.events.AutoMessengerPlayerListener;
import org.hytalehq.economy.automessenger.service.BroadcastScheduler;
import org.hytalehq.economy.automessenger.service.BroadcastService;
import org.hytalehq.economy.automessenger.service.MessageProcessor;

import java.io.File;
import java.io.IOException;

public class AutoMessengerManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final EconomyPlugin economyPlugin;

    private ConfigManager configManager;
    private MessageProcessor messageProcessor;
    private BroadcastService broadcastService;
    private BroadcastScheduler scheduler;
    private AutoMessengerCommand command;
    private AutoMessengerPlayerListener playerListener;
    private boolean initialized = false;

    public AutoMessengerManager(EconomyPlugin economyPlugin) {
        this.economyPlugin = economyPlugin;
    }

    public void initialize() {
        LOGGER.atInfo().log("Initializing Auto-Messenger system...");

        try {
            File dataFolder = getDataDirectory();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }

            configManager = new ConfigManager(dataFolder);
            configManager.load();

            command = new AutoMessengerCommand(configManager, null);
            economyPlugin.getCommandRegistry().registerCommand(command);
            LOGGER.atInfo().log("Command registered: /automessenger");

            scheduleDeferredInitialization();

        } catch (Exception e) {
            LOGGER.atSevere().log("Error during auto-messenger initialization: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void scheduleDeferredInitialization() {
        new Thread(() -> {
            try {
                for (int i = 0; i < 30; i++) {
                    Thread.sleep(1000);

                    World world = getDefaultWorld();
                    if (world != null) {
                        LOGGER.atInfo().log("World available, completing auto-messenger initialization...");
                        completeInitialization(world);
                        return;
                    }
                }

                LOGGER.atWarning().log("No world available after 30 seconds. Auto-Messenger broadcasting disabled.");
                LOGGER.atWarning().log("Commands are still available for configuration management.");

            } catch (Exception e) {
                LOGGER.atSevere().log("Error during deferred auto-messenger initialization: " + e.getMessage());
                e.printStackTrace();
            }
        }, "AutoMessenger-Init").start();
    }

    private synchronized void completeInitialization(World world) {
        if (initialized) {
            return;
        }

        try {
            long startTime = System.currentTimeMillis();

            messageProcessor = new MessageProcessor(configManager);
            broadcastService = new BroadcastService(world);
            scheduler = new BroadcastScheduler(world, configManager, messageProcessor, broadcastService);

            playerListener = new AutoMessengerPlayerListener(economyPlugin, scheduler, broadcastService);
            playerListener.register();

            if (configManager.isEnabled()) {
                scheduler.start();
                if (command != null) {
                    command.setScheduler(scheduler);
                }
                LOGGER.atInfo().log("Broadcast scheduler started");
            } else {
                LOGGER.atInfo().log("Broadcasting is disabled in configuration");
            }

            initialized = true;
            long elapsed = System.currentTimeMillis() - startTime;
            LOGGER.atInfo().log("Auto-Messenger system initialized successfully in " + elapsed + "ms");

        } catch (Exception e) {
            LOGGER.atSevere().log("Error completing auto-messenger initialization: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private World getDefaultWorld() {
        try {
            Universe universe = Universe.get();
            if (universe != null) {
                var worlds = universe.getWorlds();
                if (!worlds.isEmpty()) {
                    return worlds.values().iterator().next();
                }
            }
        } catch (Exception e) {

        }
        return null;
    }

    public void shutdown() {
        LOGGER.atInfo().log("Shutting down Auto-Messenger system...");

        if (playerListener != null) {
            playerListener.unregister();
        }

        if (scheduler != null) {
            scheduler.stop();
        }

        LOGGER.atInfo().log("Auto-Messenger system shutdown complete.");
    }

    public void reload() {
        try {
            if (configManager != null) {
                configManager.reload();
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to reload auto-messenger config: " + e.getMessage());
        }
    }

    public File getDataDirectory() {
        return new File(economyPlugin.getDataFolder(), "auto-messenger");
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public BroadcastScheduler getScheduler() {
        return scheduler;
    }

    public boolean isInitialized() {
        return initialized;
    }
}
