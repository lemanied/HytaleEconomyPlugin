package org.hytalehq.economy.automessenger.service;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import org.hytalehq.economy.automessenger.model.AnnouncementType;
import org.hytalehq.economy.automessenger.util.MessageUtil;

import java.util.logging.Logger;

public class BroadcastService {

    private static final Logger LOGGER = Logger.getLogger(BroadcastService.class.getName());

    private final World world;

    public BroadcastService(World world) {
        this.world = world;
    }

    public void broadcast(String message) {
        if (message == null || message.isEmpty()) {
            LOGGER.warning("Attempted to broadcast null or empty message");
            return;
        }

        try {
            Universe universe = Universe.get();
            if (universe != null) {
                Message msg = MessageUtil.format(message);

                for (World w : universe.getWorlds().values()) {
                    try {
                        w.sendMessage(msg);
                    } catch (Exception e) {
                        LOGGER.warning("Failed to send message to world " + w.getName() + ": " + e.getMessage());
                    }
                }
            } else {
                world.sendMessage(MessageUtil.format(message));
            }

        } catch (Exception e) {
            LOGGER.severe("Error broadcasting message: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void logBroadcast(AnnouncementType type, String message) {
        if (type == null) {
            LOGGER.info("[BROADCAST] " + message);
        } else {
            LOGGER.info("[BROADCAST:" + type.getKey().toUpperCase() + "] " + message);
        }
    }

    public int getOnlinePlayerCount() {
        try {
            return world.getPlayerCount();
        } catch (Exception e) {
            LOGGER.warning("Error getting player count: " + e.getMessage());
            return 0;
        }
    }
}
