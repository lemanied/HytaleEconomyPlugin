package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.ConfigPaths;
import org.hytalehq.economy.migration.SchemaMigrationService;
import org.hytalehq.economy.migration.SchemaType;
import org.hytalehq.economy.service.AchievementService;

import java.io.*;
import java.util.Set;
import java.util.concurrent.*;

public class StatsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static StatsManager instance;

    private final EconomyPlugin plugin;
    private final File statsFolder;
    private final ConcurrentHashMap<String, PlayerStats> statsCache;
    private final BlockingQueue<StatEvent> eventQueue;
    private final ExecutorService processor;
    private final ScheduledExecutorService saveScheduler;
    private final Object saveLock = new Object();
    private volatile boolean running = true;

    private static final int SAVE_INTERVAL_SECONDS = 30;
    private static final int QUEUE_CAPACITY = 100_000;

    public StatsManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        this.statsFolder = ConfigPaths.getDirectory(plugin.getDataFolder(), ConfigPaths.DIR_STATS);
        this.statsCache = new ConcurrentHashMap<>();
        this.eventQueue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);

        this.processor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "EconomyStats-Processor");
            t.setDaemon(true);
            return t;
        });

        this.saveScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "EconomyStats-SaveScheduler");
            t.setDaemon(true);
            return t;
        });

        processor.submit(this::processLoop);

        saveScheduler.scheduleAtFixedRate(
            this::saveAll,
            SAVE_INTERVAL_SECONDS,
            SAVE_INTERVAL_SECONDS,
            TimeUnit.SECONDS
        );

        instance = this;
        LOGGER.atInfo().log("StatsManager initialized with queue capacity " + QUEUE_CAPACITY);
    }

    public static StatsManager getInstance() {
        return instance;
    }

    public void queueStat(String username, StatType type) {
        queueStat(username, type, 1);
    }

    public void queueStat(String username, StatType type, long value) {
        StatEvent event = StatEvent.withValue(username, type, value);
        if (!eventQueue.offer(event)) {
            LOGGER.atWarning().log("Stats queue full, dropping event for " + username + " type " + type);
        }
    }

    public void queueEquipmentWorn(String username, String itemId) {

        StatEvent event = new StatEvent(username.toLowerCase(), StatType.EQUIPMENT_WORN, itemId.hashCode(), System.currentTimeMillis());
        if (!eventQueue.offer(event)) {
            LOGGER.atWarning().log("Stats queue full, dropping equipment event for " + username);
        }

        PlayerStats stats = getOrCreateStats(username);
        stats.trackEquipmentWorn(itemId);
    }

    private void processLoop() {
        LOGGER.atInfo().log("Stats processor thread started.");
        while (running) {
            try {
                StatEvent event = eventQueue.poll(100, TimeUnit.MILLISECONDS);
                if (event != null) {
                    processEvent(event);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                LOGGER.atWarning().log("Error processing stat event: " + e.getMessage());
            }
        }
        LOGGER.atInfo().log("Stats processor thread stopped.");
    }

    private void processEvent(StatEvent event) {
        PlayerStats stats = getOrCreateStats(event.username());

        switch (event.type()) {
            case BLOCK_BROKEN -> stats.incrementBlocksBroken();
            case BLOCK_PLACED -> stats.incrementBlocksPlaced();
            case PLAYER_KILLED -> stats.incrementPlayersKilled();
            case MOB_KILLED -> stats.incrementMobsKilled();
            case DEATH -> stats.incrementDeaths();
            case ITEM_CRAFTED -> stats.addItemsCrafted(event.value());
            case DISTANCE_MOVED -> stats.addDistanceTravelled(event.value() / 100.0);
            case EQUIPMENT_WORN -> {

            }
        }

        AchievementService achievementService = AchievementService.getInstance();
        if (achievementService != null) {
            achievementService.checkStatAchievements(event.username());
        }
    }

    public PlayerStats getOrCreateStats(String username) {
        String key = username.toLowerCase();
        return statsCache.computeIfAbsent(key, this::loadOrCreateStats);
    }

    private PlayerStats loadOrCreateStats(String username) {
        File playerFile = new File(statsFolder, username + ".json");

        if (playerFile.exists()) {
            try (Reader reader = new FileReader(playerFile)) {
                JsonObject jsonData = GSON.fromJson(reader, JsonObject.class);

                SchemaMigrationService sms = SchemaMigrationService.getInstance();
                if (sms != null && jsonData != null && sms.migratePlayerData(SchemaType.PLAYER_STATS, jsonData)) {
                    try (Writer writer = new FileWriter(playerFile)) {
                        GSON.toJson(jsonData, writer);
                    }
                }

                PlayerStats stats = GSON.fromJson(jsonData, PlayerStats.class);
                if (stats != null) {
                    stats.postDeserialize();
                    return stats;
                }
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to load stats for " + username + ": " + e.getMessage());
            }
        }

        return new PlayerStats(username);
    }

    public PlayerStats getCachedStats(String username) {
        return statsCache.get(username.toLowerCase());
    }

    public void saveAll() {
        int count = 0;
        for (var entry : statsCache.entrySet()) {
            savePlayerStats(entry.getKey(), entry.getValue());
            count++;
        }
        if (count > 0) {
            LOGGER.atInfo().log("Saved stats for " + count + " players.");
        }
    }

    private void savePlayerStats(String username, PlayerStats stats) {
        File playerFile = new File(statsFolder, username + ".json");

        synchronized (saveLock) {
            try (Writer writer = new FileWriter(playerFile)) {
                GSON.toJson(stats, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save stats for " + username + ": " + e.getMessage());
            }
        }
    }

    public void updatePlayerPosition(String username, double x, double y, double z) {
        PlayerStats stats = getOrCreateStats(username);
        double distance = stats.updatePosition(x, y, z);

        if (distance > 0.1) {

            long centimeters = (long) (distance * 100);
            StatEvent event = StatEvent.withValue(username, StatType.DISTANCE_MOVED, centimeters);
            eventQueue.offer(event);
        }
    }

    public void resetPositionTracking(String username) {
        PlayerStats stats = getCachedStats(username);
        if (stats != null) {
            stats.resetPositionTracking();
        }
    }

    private final Set<String> onlinePlayers = ConcurrentHashMap.newKeySet();

    public void playerOnline(String username) {
        onlinePlayers.add(username.toLowerCase());
    }

    public void playerOffline(String username) {
        String key = username.toLowerCase();
        onlinePlayers.remove(key);
        resetPositionTracking(key);

        PlayerStats stats = getCachedStats(key);
        if (stats != null) {
            savePlayerStats(key, stats);
        }
    }

    public Set<String> getOnlinePlayers() {
        return Set.copyOf(onlinePlayers);
    }

    public void shutdown() {
        LOGGER.atInfo().log("Shutting down StatsManager...");
        running = false;

        processor.shutdown();
        try {
            if (!processor.awaitTermination(5, TimeUnit.SECONDS)) {
                processor.shutdownNow();
            }
        } catch (InterruptedException e) {
            processor.shutdownNow();
        }

        saveScheduler.shutdown();
        try {
            if (!saveScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                saveScheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            saveScheduler.shutdownNow();
        }

        saveAll();
        LOGGER.atInfo().log("StatsManager shutdown complete.");
    }

    public int getQueueSize() {
        return eventQueue.size();
    }

    public int getCacheSize() {
        return statsCache.size();
    }
}
