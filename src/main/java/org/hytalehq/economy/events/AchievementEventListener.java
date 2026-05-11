package org.hytalehq.economy.events;

import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.service.AchievementService;

import java.util.ArrayList;
import java.util.List;

public class AchievementEventListener {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final EconomyPlugin plugin;
    private final List<EventRegistration<?, ?>> registrations = new ArrayList<>();

    public AchievementEventListener(EconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {

        registrations.add(plugin.getEventRegistry().register(
            PlayerConnectEvent.class,
            this::onPlayerConnect
        ));

        LOGGER.atInfo().log("AchievementEventListener registered for player events.");
    }

    public void unregister() {
        for (EventRegistration<?, ?> registration : registrations) {
            registration.unregister();
        }
        registrations.clear();
        LOGGER.atInfo().log("AchievementEventListener unregistered.");
    }

    private void onPlayerConnect(PlayerConnectEvent event) {
        PlayerRef playerRef = event.getPlayerRef();
        if (playerRef == null) {
            return;
        }

        String username = playerRef.getUsername();
        if (username == null || username.isEmpty()) {
            return;
        }

        AchievementService achievementService = AchievementService.getInstance();
        if (achievementService == null) {
            LOGGER.atWarning().log("AchievementService not available during player connect.");
            return;
        }

        achievementService.trackEvent(username, "login");

        achievementService.checkStatAchievements(username);

        LOGGER.atInfo().log("Tracked login event for " + username);
    }

    public static void trackBlockBreak(String username) {
        AchievementService achievementService = AchievementService.getInstance();
        if (achievementService != null) {
            achievementService.trackEvent(username, "break_block");
        }
    }

    public static void trackBlockPlace(String username) {
        AchievementService achievementService = AchievementService.getInstance();
        if (achievementService != null) {
            achievementService.trackEvent(username, "place_block");
        }
    }

    public static void trackPlayerKill(String username) {
        AchievementService achievementService = AchievementService.getInstance();
        if (achievementService != null) {
            achievementService.trackEvent(username, "kill_player");
        }
    }
}
