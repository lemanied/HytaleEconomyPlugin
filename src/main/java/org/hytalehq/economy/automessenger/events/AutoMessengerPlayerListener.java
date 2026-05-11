package org.hytalehq.economy.automessenger.events;

import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import org.hytalehq.economy.automessenger.service.BroadcastScheduler;
import org.hytalehq.economy.automessenger.service.BroadcastService;

import java.util.ArrayList;
import java.util.List;

public class AutoMessengerPlayerListener {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final JavaPlugin plugin;
    private final BroadcastScheduler scheduler;
    private final BroadcastService broadcastService;
    private final List<EventRegistration<?, ?>> registrations = new ArrayList<>();

    public AutoMessengerPlayerListener(JavaPlugin plugin, BroadcastScheduler scheduler, BroadcastService broadcastService) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.broadcastService = broadcastService;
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

        LOGGER.atInfo().log("AutoMessengerPlayerListener registered for player join/leave events");
    }

    public void unregister() {
        for (EventRegistration<?, ?> registration : registrations) {
            registration.unregister();
        }
        registrations.clear();
        LOGGER.atInfo().log("AutoMessengerPlayerListener unregistered");
    }

    private void onPlayerConnect(PlayerConnectEvent event) {
        int playerCount = broadcastService.getOnlinePlayerCount();
        LOGGER.atInfo().log("Player joined. Online players: " + playerCount);

        if (playerCount == 1 && scheduler.isPaused()) {
            LOGGER.atInfo().log("First player online - resuming broadcast scheduler");
            scheduler.resume();
        }
    }

    private void onPlayerDisconnect(PlayerDisconnectEvent event) {
        int playerCount = broadcastService.getOnlinePlayerCount();
        LOGGER.atInfo().log("Player left. Online players: " + playerCount);

        if (playerCount == 0 && !scheduler.isPaused()) {
            LOGGER.atInfo().log("No players online - pausing broadcast scheduler");
            scheduler.pause();
        }
    }
}
