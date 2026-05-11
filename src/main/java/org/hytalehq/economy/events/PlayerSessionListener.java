package org.hytalehq.economy.events;

import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.service.AchievementService;
import org.hytalehq.economy.util.PrefixHelper;

import java.util.ArrayList;
import java.util.List;

public class PlayerSessionListener {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final EconomyPlugin plugin;
    private final List<EventRegistration<?, ?>> registrations = new ArrayList<>();

    public PlayerSessionListener(EconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {

        registrations.add(plugin.getEventRegistry().register(
            PlayerConnectEvent.class,
            this::onPlayerConnect
        ));

        registrations.add(plugin.getEventRegistry().register(
            PlayerDisconnectEvent.class,
            this::onPlayerDisconnect
        ));

        LOGGER.atInfo().log("PlayerSessionListener registered for connect/disconnect events.");
    }

    public void unregister() {
        for (EventRegistration<?, ?> registration : registrations) {
            registration.unregister();
        }
        registrations.clear();
        LOGGER.atInfo().log("PlayerSessionListener unregistered.");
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

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) {
            LOGGER.atWarning().log("GlobalPlayerDataManager not available during player connect.");
            return;
        }

        gpdm.getOrCreatePlayer(playerRef.getUuid(), username);
        gpdm.startSession(username);
        gpdm.playerJoined(username);

        PrefixHelper.applyPrefix(username);

        LOGGER.atInfo().log("Player " + username + " connected - playtime session started.");
    }

    private void onPlayerDisconnect(PlayerDisconnectEvent event) {

        PlayerRef playerRef = event.getPlayerRef();
        if (playerRef == null) {
            return;
        }

        String username = playerRef.getUsername();
        if (username == null || username.isEmpty()) {
            return;
        }

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) {
            LOGGER.atWarning().log("GlobalPlayerDataManager not available during player disconnect.");
            return;
        }

        long sessionMinutes = gpdm.endSession(username);

        AchievementService achievementService = AchievementService.getInstance();
        if (achievementService != null) {
            achievementService.checkStatAchievements(username);
        }

        gpdm.playerLeft(username);

        LOGGER.atInfo().log("Player " + username + " disconnected - session ended. Duration: " + sessionMinutes + " minutes.");
    }
}
