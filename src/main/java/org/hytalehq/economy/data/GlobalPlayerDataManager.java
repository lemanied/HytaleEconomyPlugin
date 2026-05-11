package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.migration.SchemaMigrationService;
import org.hytalehq.economy.migration.SchemaType;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.hytalehq.economy.config.ConfigPaths;

public class GlobalPlayerDataManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static GlobalPlayerDataManager instance;

    private final EconomyPlugin plugin;
    private final File globalPlayersFolder;
    private final Map<String, GlobalPlayerData> playerCache;
    private final Set<String> onlinePlayers;
    private final Object saveLock = new Object();

    public GlobalPlayerDataManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        this.globalPlayersFolder = ConfigPaths.getDirectory(plugin.getDataFolder(), ConfigPaths.DATA_GLOBAL_PLAYERS);
        this.playerCache = new ConcurrentHashMap<>();
        this.onlinePlayers = ConcurrentHashMap.newKeySet();

        instance = this;
        LOGGER.atInfo().log("GlobalPlayerDataManager initialized.");
    }

    public static GlobalPlayerDataManager getInstance() {
        return instance;
    }

    public GlobalPlayerData getOrCreatePlayer(String username) {
        return getOrCreatePlayer(username, username);
    }

    public GlobalPlayerData getOrCreatePlayer(String username, String displayName) {
        String key = username.toLowerCase();

        GlobalPlayerData data = playerCache.get(key);
        if (data != null) {

            if (displayName != null && !displayName.equals(data.getLastKnownName())) {
                data.setLastKnownName(displayName);
            }
            return data;
        }

        data = loadPlayerData(key);
        if (data != null) {
            if (displayName != null && !displayName.equals(data.getLastKnownName())) {
                data.setLastKnownName(displayName);
            }
            playerCache.put(key, data);
            return data;
        }

        data = new GlobalPlayerData(key, displayName != null ? displayName : username);
        playerCache.put(key, data);
        savePlayerData(data);

        LOGGER.atInfo().log("Created new global player data for: " + username);
        return data;
    }

    public GlobalPlayerData getOrCreatePlayer(UUID uuid, String username) {
        GlobalPlayerData data = getOrCreatePlayer(username, username);
        if (uuid != null && (data.getUuid() == null || !data.getUuid().equals(uuid.toString()))) {
            data.setUuid(uuid.toString());
        }
        return data;
    }

    public GlobalPlayerData getPlayer(String username) {
        String key = username.toLowerCase();

        GlobalPlayerData data = playerCache.get(key);
        if (data != null) {
            return data;
        }

        data = loadPlayerData(key);
        if (data != null) {
            playerCache.put(key, data);
        }
        return data;
    }

    public long getPremiumBalance(String username) {
        GlobalPlayerData data = getPlayer(username);
        return data != null ? data.getPremiumBalance() : 0;
    }

    public boolean addPremiumBalance(String username, long amount) {
        GlobalPlayerData data = getOrCreatePlayer(username);
        boolean result = data.addPremiumBalance(amount);
        if (result) {
            savePlayerData(data);
        }
        return result;
    }

    public boolean removePremiumBalance(String username, long amount) {
        GlobalPlayerData data = getPlayer(username);
        if (data == null) return false;

        boolean result = data.removePremiumBalance(amount);
        if (result) {
            savePlayerData(data);
        }
        return result;
    }

    public boolean setPremiumBalance(String username, long amount) {
        GlobalPlayerData data = getOrCreatePlayer(username);
        boolean result = data.setPremiumBalance(amount);
        if (result) {
            savePlayerData(data);
        }
        return result;
    }

    public boolean hasPremiumBalance(String username, long amount) {
        GlobalPlayerData data = getPlayer(username);
        return data != null && data.hasPremiumBalance(amount);
    }

    public void startSession(String username) {
        GlobalPlayerData data = getOrCreatePlayer(username);
        data.startSession();
        savePlayerData(data);
    }

    public long endSession(String username) {
        GlobalPlayerData data = getPlayer(username);
        if (data == null) return 0;

        long sessionMinutes = data.endSession();
        savePlayerData(data);
        return sessionMinutes;
    }

    public long getTotalPlaytime(String username) {
        GlobalPlayerData data = getPlayer(username);
        return data != null ? data.getTotalPlaytimeWithSession() : 0;
    }

    public long updatePlaytime(String username) {
        GlobalPlayerData data = getPlayer(username);
        if (data == null || !data.hasActiveSession()) return 0;

        long sessionMinutes = data.getCurrentSessionMinutes();

        data.setTotalPlaytimeMinutes(data.getTotalPlaytimeMinutes() + sessionMinutes);
        data.startSession();
        savePlayerData(data);
        return sessionMinutes;
    }

    public boolean hasClaimedReward(String username, String rewardId) {
        GlobalPlayerData data = getPlayer(username);
        return data != null && data.hasClaimedReward(rewardId);
    }

    public void markRewardClaimed(String username, String rewardId) {
        GlobalPlayerData data = getOrCreatePlayer(username);
        data.claimReward(rewardId);
        savePlayerData(data);
    }

    public boolean addTag(String username, String tagId) {
        GlobalPlayerData data = getOrCreatePlayer(username);
        boolean result = data.addTag(tagId);
        if (result) savePlayerData(data);
        return result;
    }

    public boolean removeTag(String username, String tagId) {
        GlobalPlayerData data = getPlayer(username);
        if (data == null) return false;
        boolean result = data.removeTag(tagId);
        if (result) savePlayerData(data);
        return result;
    }

    public List<String> getOwnedTags(String username) {
        GlobalPlayerData data = getPlayer(username);
        return data != null ? data.getOwnedTags() : new ArrayList<>();
    }

    public String getCurrentTag(String username) {
        GlobalPlayerData data = getPlayer(username);
        return data != null ? data.getCurrentTag() : null;
    }

    public void playerJoined(String username) {
        onlinePlayers.add(username.toLowerCase());
    }

    public void playerLeft(String username) {
        onlinePlayers.remove(username.toLowerCase());
    }

    public Set<String> getOnlinePlayers() {
        return new HashSet<>(onlinePlayers);
    }

    public boolean isOnline(String username) {
        return onlinePlayers.contains(username.toLowerCase());
    }

    public List<GlobalPlayerData> getTopPremiumBalances(int limit) {
        List<GlobalPlayerData> allPlayers = getAllPlayersFromDisk();
        allPlayers.sort((a, b) -> Long.compare(b.getPremiumBalance(), a.getPremiumBalance()));
        return allPlayers.subList(0, Math.min(limit, allPlayers.size()));
    }

    public List<GlobalPlayerData> getTopPlaytimes(int limit) {
        List<GlobalPlayerData> allPlayers = getAllPlayersFromDisk();
        allPlayers.sort((a, b) -> Long.compare(b.getTotalPlaytimeWithSession(), a.getTotalPlaytimeWithSession()));
        return allPlayers.subList(0, Math.min(limit, allPlayers.size()));
    }

    private GlobalPlayerData loadPlayerData(String username) {
        File playerFile = new File(globalPlayersFolder, username + ".json");
        if (!playerFile.exists()) {
            return null;
        }

        try (Reader reader = new FileReader(playerFile)) {
            JsonObject jsonData = GSON.fromJson(reader, JsonObject.class);

            SchemaMigrationService sms = SchemaMigrationService.getInstance();
            if (sms != null && jsonData != null && sms.migratePlayerData(SchemaType.GLOBAL_PLAYER_DATA, jsonData)) {
                try (Writer writer = new FileWriter(playerFile)) {
                    GSON.toJson(jsonData, writer);
                }
            }

            return GSON.fromJson(jsonData, GlobalPlayerData.class);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load global player data for " + username + ": " + e.getMessage());
            return null;
        }
    }

    private void savePlayerData(GlobalPlayerData data) {
        if (data == null || data.getUsername() == null) return;

        File playerFile = new File(globalPlayersFolder, data.getUsername() + ".json");

        synchronized (saveLock) {
            try (Writer writer = new FileWriter(playerFile)) {
                GSON.toJson(data, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save global player data for " + data.getUsername() + ": " + e.getMessage());
            }
        }
    }

    public void savePlayer(String username) {
        String key = username.toLowerCase();
        GlobalPlayerData data = playerCache.get(key);
        if (data != null) {
            savePlayerData(data);
        }
    }

    public void saveAll() {
        for (GlobalPlayerData data : playerCache.values()) {
            savePlayerData(data);
        }
    }

    public List<GlobalPlayerData> getAllPlayersFromDisk() {
        List<GlobalPlayerData> players = new ArrayList<>();

        File[] playerFiles = globalPlayersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (playerFiles == null) {
            return players;
        }

        for (File playerFile : playerFiles) {
            try (Reader reader = new FileReader(playerFile)) {
                GlobalPlayerData data = GSON.fromJson(reader, GlobalPlayerData.class);
                if (data != null) {

                    playerCache.put(data.getUsername(), data);
                    players.add(data);
                }
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to load global player file: " + playerFile.getName());
            }
        }

        return players;
    }

    public void clearCache() {
        playerCache.clear();
    }
}
