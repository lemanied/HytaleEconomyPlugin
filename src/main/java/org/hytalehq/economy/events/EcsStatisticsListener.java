package org.hytalehq.economy.events;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.StatType;
import org.hytalehq.economy.data.StatsManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class EcsStatisticsListener {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final int POSITION_POLL_INTERVAL_SECONDS = 2;

    private final EconomyPlugin plugin;
    private final List<EventRegistration<?, ?>> registrations = new ArrayList<>();
    private ScheduledExecutorService positionTracker;

    public EcsStatisticsListener(EconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager == null) {
            LOGGER.atWarning().log("StatsManager not available, cannot register statistics listener.");
            return;
        }

        registrations.add(plugin.getEventRegistry().register(
            PlayerConnectEvent.class,
            this::onPlayerConnect
        ));

        registrations.add(plugin.getEventRegistry().register(
            PlayerDisconnectEvent.class,
            this::onPlayerDisconnect
        ));

        startPositionTracking();

        LOGGER.atInfo().log("EcsStatisticsListener registered for player session events.");
        LOGGER.atInfo().log("Note: Block/craft events require manual tracking via static methods until ECS integration.");
    }

    public void unregister() {
        stopPositionTracking();

        for (EventRegistration<?, ?> registration : registrations) {
            try {
                registration.unregister();
            } catch (Exception e) {
                LOGGER.atWarning().log("Error unregistering event: " + e.getMessage());
            }
        }
        registrations.clear();
        LOGGER.atInfo().log("EcsStatisticsListener unregistered.");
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

        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.playerOnline(username);

            statsManager.getOrCreateStats(username);
            statsManager.resetPositionTracking(username);
        }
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

        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.playerOffline(username);
        }
    }

    private void startPositionTracking() {
        positionTracker = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "EconomyStats-PositionTracker");
            t.setDaemon(true);
            return t;
        });

        positionTracker.scheduleAtFixedRate(this::pollPlayerPositions,
            POSITION_POLL_INTERVAL_SECONDS, POSITION_POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);

        LOGGER.atInfo().log("Position tracking started (polling every " + POSITION_POLL_INTERVAL_SECONDS + "s).");
    }

    private void stopPositionTracking() {
        if (positionTracker != null) {
            positionTracker.shutdown();
            try {
                if (!positionTracker.awaitTermination(3, TimeUnit.SECONDS)) {
                    positionTracker.shutdownNow();
                }
            } catch (InterruptedException e) {
                positionTracker.shutdownNow();
            }
            positionTracker = null;
            LOGGER.atInfo().log("Position tracking stopped.");
        }
    }

    private void pollPlayerPositions() {
        try {
            Universe universe = Universe.get();
            if (universe == null) return;

            for (World world : universe.getWorlds().values()) {
                try {
                    for (PlayerRef playerRef : world.getPlayerRefs()) {
                        String username = playerRef.getUsername();
                        if (username == null || username.isEmpty()) continue;

                        world.execute(() -> {
                            try {
                                Ref<EntityStore> entityRef = playerRef.getReference();
                                if (entityRef == null || !entityRef.isValid()) return;

                                Store<EntityStore> store = entityRef.getStore();
                                TransformComponent transform = store.getComponent(
                                    entityRef, TransformComponent.getComponentType());

                                if (transform != null) {
                                    Vector3d pos = transform.getPosition();
                                    if (pos != null) {
                                        updatePlayerPosition(username, pos.getX(), pos.getY(), pos.getZ());
                                    }
                                }
                            } catch (Exception e) {

                            }
                        });
                    }
                } catch (Exception e) {

                }
            }
        } catch (Exception e) {
            LOGGER.atWarning().log("Error polling player positions: " + e.getMessage());
        }
    }

    public static void trackBlockBreak(String username) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueStat(username, StatType.BLOCK_BROKEN);
        }

        AchievementEventListener.trackBlockBreak(username);
    }

    public static void trackBlockPlace(String username) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueStat(username, StatType.BLOCK_PLACED);
        }

        AchievementEventListener.trackBlockPlace(username);
    }

    public static void trackItemCrafted(String username, int quantity) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueStat(username, StatType.ITEM_CRAFTED, quantity);
        }
    }

    public static void trackItemCrafted(String username) {
        trackItemCrafted(username, 1);
    }

    public static void trackEquipmentWorn(String username, String itemId) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueEquipmentWorn(username, itemId);
        }
    }

    public static void trackPlayerKill(String killerUsername) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueStat(killerUsername, StatType.PLAYER_KILLED);
        }

        AchievementEventListener.trackPlayerKill(killerUsername);
    }

    public static void trackMobKill(String username) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueStat(username, StatType.MOB_KILLED);
        }
    }

    public static void trackDeath(String username) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.queueStat(username, StatType.DEATH);
        }
    }

    public static void updatePlayerPosition(String username, double x, double y, double z) {
        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            statsManager.updatePlayerPosition(username, x, y, z);
        }
    }
}
