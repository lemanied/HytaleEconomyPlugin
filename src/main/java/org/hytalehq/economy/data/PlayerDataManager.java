package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.util.DebugLogger;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class PlayerDataManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static PlayerDataManager defaultInstance;

    private final EconomyPlugin plugin;
    private final String worldId;
    private final File playersFolder;

    private final Map<String, PlayerData> playerCache;
    private final Object saveLock = new Object();

    public PlayerDataManager(EconomyPlugin plugin, String worldId) {
        long start = System.nanoTime();
        DebugLogger.logAlways("PlayerDataManager", "CONSTRUCTOR START for world '" + worldId + "'");
        DebugLogger.logThread("PlayerDataManager", "constructor");

        this.plugin = plugin;
        this.worldId = worldId;

        this.playersFolder = new File(plugin.getDataFolder(), "worlds/" + worldId + "/players");
        this.playerCache = new ConcurrentHashMap<>();
        DebugLogger.log("PlayerDataManager", "Players folder: " + playersFolder);

        if (!playersFolder.exists()) {
            DebugLogger.log("PlayerDataManager", "Creating players folder...");
            playersFolder.mkdirs();
        }

        migrateFromUuidFiles();

        DebugLogger.logTiming("PlayerDataManager", "CONSTRUCTOR END", start);
        LOGGER.atInfo().log("PlayerDataManager initialized for world '" + worldId + "'. Data folder: " + playersFolder.getAbsolutePath());
    }

    public PlayerDataManager(EconomyPlugin plugin) {
        this(plugin, "default");
        defaultInstance = this;
    }

    public String getWorldId() {
        return worldId;
    }

    @Deprecated
    public static PlayerDataManager getInstance() {
        return defaultInstance;
    }

    public PlayerData getOrCreatePlayer(String username) {
        return getOrCreatePlayer(username, username);
    }

    public PlayerData getOrCreatePlayer(String username, String displayName) {
        String key = username.toLowerCase();

        PlayerData cached = playerCache.get(key);
        if (cached != null) {
            cached.setLastKnownName(displayName);
            cached.updateLastSeen();
            return cached;
        }

        PlayerData data = loadPlayerDataByUsername(key);
        if (data != null) {
            data.setLastKnownName(displayName);
            data.updateLastSeen();
            playerCache.put(key, data);
            savePlayerData(data);
            return data;
        }

        data = new PlayerData(username, displayName);
        playerCache.put(key, data);
        savePlayerData(data);
        LOGGER.atInfo().log("Created new player data for " + displayName + " (username: " + key + ")");
        return data;
    }

    public PlayerData getOrCreatePlayer(UUID uuid, String username) {
        String key = username.toLowerCase();

        PlayerData cached = playerCache.get(key);
        if (cached != null) {
            cached.setLastKnownName(username);
            cached.updateLastSeen();

            if (!cached.hasUuid() || !uuid.toString().equals(cached.getUuid())) {
                cached.setUuid(uuid);
                savePlayerData(cached);
            }
            return cached;
        }

        PlayerData data = loadPlayerDataByUsername(key);
        if (data != null) {
            data.setLastKnownName(username);
            data.updateLastSeen();

            if (!data.hasUuid() || !uuid.toString().equals(data.getUuid())) {
                data.setUuid(uuid);
            }
            playerCache.put(key, data);
            savePlayerData(data);
            return data;
        }

        data = tryLazyMigrationFromUuid(uuid, username);
        if (data != null) {
            playerCache.put(key, data);
            return data;
        }

        data = new PlayerData(uuid, username);
        playerCache.put(key, data);
        savePlayerData(data);
        LOGGER.atInfo().log("Created new player data for " + username + " (" + uuid + ")");
        return data;
    }

    private PlayerData tryLazyMigrationFromUuid(UUID uuid, String username) {
        File uuidFile = new File(playersFolder, uuid.toString() + ".json");
        if (!uuidFile.exists()) {
            return null;
        }

        try (Reader reader = new FileReader(uuidFile)) {
            PlayerData data = GSON.fromJson(reader, PlayerData.class);
            if (data != null) {

                String key = username.toLowerCase();
                data.setUsername(key);
                data.setLastKnownName(username);
                data.setUuid(uuid);
                data.updateLastSeen();

                savePlayerData(data);

                if (uuidFile.delete()) {
                    LOGGER.atInfo().log("Lazy migration: " + uuid + " -> " + key + ".json (balance: " + data.getBalance() + ")");
                } else {
                    LOGGER.atWarning().log("Lazy migration: saved " + key + ".json but failed to delete old UUID file");
                }

                return data;
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to lazy migrate player file for " + uuid + ": " + e.getMessage());
        }

        return null;
    }

    public PlayerData getPlayer(String username) {
        String key = username.toLowerCase();

        PlayerData cached = playerCache.get(key);
        if (cached != null) {
            return cached;
        }

        PlayerData data = loadPlayerDataByUsername(key);
        if (data != null) {
            playerCache.put(key, data);
        }
        return data;
    }

    public PlayerData getPlayerByName(String playerName) {
        return getPlayer(playerName);
    }

    public long getBalance(String username) {
        PlayerData data = getPlayer(username);
        return data != null ? data.getBalance() : 0;
    }

    public boolean setBalance(String username, long amount) {
        if (amount < 0) return false;

        PlayerData data = getOrCreatePlayer(username);
        data.setBalance(amount);
        savePlayerData(data);
        return true;
    }

    public boolean addBalance(String username, long amount) {
        if (amount <= 0) return false;

        PlayerData data = getOrCreatePlayer(username);
        boolean success = data.addBalance(amount);
        if (success) {
            savePlayerData(data);
        }
        return success;
    }

    public boolean removeBalance(String username, long amount) {
        if (amount <= 0) return false;

        PlayerData data = getPlayer(username);
        if (data == null) return false;

        boolean success = data.removeBalance(amount);
        if (success) {
            savePlayerData(data);
        }
        return success;
    }

    public boolean hasBalance(String username, long amount) {
        PlayerData data = getPlayer(username);
        return data != null && data.hasBalance(amount);
    }

    public boolean transfer(String fromUsername, String toUsername, long amount) {
        if (amount <= 0) return false;
        if (fromUsername.equalsIgnoreCase(toUsername)) return false;

        synchronized (saveLock) {
            PlayerData fromData = getPlayer(fromUsername);
            if (fromData == null) {
                return false;
            }

            long originalFromBalance = fromData.getBalance();
            if (originalFromBalance < amount) {
                return false;
            }

            PlayerData toData = getOrCreatePlayer(toUsername);
            long originalToBalance = toData.getBalance();

            if (!fromData.removeBalance(amount)) {
                return false;
            }

            if (fromData.getBalance() != originalFromBalance - amount) {

                fromData.addBalance(amount);
                return false;
            }

            if (!toData.addBalance(amount)) {

                fromData.addBalance(amount);
                return false;
            }

            if (toData.getBalance() != originalToBalance + amount) {

                fromData.addBalance(amount);
                toData.removeBalance(amount);
                return false;
            }

            savePlayerData(fromData);
            savePlayerData(toData);

            return true;
        }
    }

    public long getBalance(UUID uuid) {

        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                return data.getBalance();
            }
        }
        return 0;
    }

    public boolean setBalance(UUID uuid, String playerName, long amount) {
        if (amount < 0) return false;

        PlayerData data = getOrCreatePlayer(uuid, playerName);
        data.setBalance(amount);
        savePlayerData(data);
        return true;
    }

    public boolean addBalance(UUID uuid, String playerName, long amount) {
        if (amount <= 0) return false;

        PlayerData data = getOrCreatePlayer(uuid, playerName);
        boolean success = data.addBalance(amount);
        if (success) {
            savePlayerData(data);
        }
        return success;
    }

    public boolean removeBalance(UUID uuid, long amount) {
        if (amount <= 0) return false;

        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                boolean success = data.removeBalance(amount);
                if (success) {
                    savePlayerData(data);
                }
                return success;
            }
        }
        return false;
    }

    public boolean hasBalance(UUID uuid, long amount) {
        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                return data.hasBalance(amount);
            }
        }
        return false;
    }

    public boolean transfer(UUID fromUuid, UUID toUuid, String toName, long amount) {

        PlayerData fromData = null;
        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && fromUuid.toString().equals(data.getUuid())) {
                fromData = data;
                break;
            }
        }
        if (fromData == null) return false;

        return transfer(fromData.getUsername(), toName, amount);
    }

    public List<PlayerData> getTopBalances(int limit) {

        loadAllPlayers();

        return playerCache.values().stream()
                .sorted((a, b) -> Long.compare(b.getBalance(), a.getBalance()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public void addPendingItem(UUID uuid, String playerName, PlayerData.PendingItem item) {
        PlayerData data = getOrCreatePlayer(uuid, playerName);
        data.addPendingItem(item);
        savePlayerData(data);
    }

    public void addPendingItem(String username, PlayerData.PendingItem item) {
        PlayerData data = getOrCreatePlayer(username);
        data.addPendingItem(item);
        savePlayerData(data);
    }

    public List<PlayerData.PendingItem> getPendingItems(String username) {
        PlayerData data = getPlayer(username);
        if (data == null) return new ArrayList<>();
        return new ArrayList<>(data.getPendingItems());
    }

    public List<PlayerData.PendingItem> getPendingItems(UUID uuid) {
        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                return new ArrayList<>(data.getPendingItems());
            }
        }
        return new ArrayList<>();
    }

    public PlayerData.PendingItem removePendingItem(UUID uuid, int index) {
        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                List<PlayerData.PendingItem> items = data.getPendingItems();
                if (index < 0 || index >= items.size()) return null;
                PlayerData.PendingItem removed = items.remove(index);
                savePlayerData(data);
                return removed;
            }
        }
        return null;
    }

    public PlayerData.PendingItem removePendingItem(String username, int index) {
        PlayerData data = getPlayer(username);
        if (data == null) return null;

        List<PlayerData.PendingItem> items = data.getPendingItems();
        if (index < 0 || index >= items.size()) return null;

        PlayerData.PendingItem removed = items.remove(index);
        savePlayerData(data);
        return removed;
    }

    public List<PlayerData.PendingItem> clearPendingItems(UUID uuid) {
        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                List<PlayerData.PendingItem> items = new ArrayList<>(data.getPendingItems());
                data.getPendingItems().clear();
                savePlayerData(data);
                return items;
            }
        }
        return new ArrayList<>();
    }

    public List<PlayerData.PendingItem> clearPendingItems(String username) {
        PlayerData data = getPlayer(username);
        if (data == null) return new ArrayList<>();

        List<PlayerData.PendingItem> items = new ArrayList<>(data.getPendingItems());
        data.getPendingItems().clear();
        savePlayerData(data);
        return items;
    }

    public String getPlayerRank(UUID uuid) {
        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                return data.getRank() != null ? data.getRank() : "default";
            }
        }
        return "default";
    }

    public String getPlayerRank(String username) {
        PlayerData data = getPlayer(username);
        if (data == null || data.getRank() == null) {
            return "default";
        }
        return data.getRank();
    }

    public void setPlayerRank(UUID uuid, String playerName, String rank) {
        PlayerData data = getOrCreatePlayer(uuid, playerName);
        data.setRank(rank);
        savePlayerData(data);
    }

    public void setPlayerRank(String username, String rank) {
        PlayerData data = getOrCreatePlayer(username);
        data.setRank(rank);
        savePlayerData(data);
    }

    public long loadBalanceFromDisk(String username) {
        String key = username.toLowerCase();
        File file = new File(playersFolder, key + ".json");
        if (!file.exists()) {
            return 0;
        }

        try (Reader reader = new FileReader(file)) {
            PlayerData data = GSON.fromJson(reader, PlayerData.class);
            return data != null ? data.getBalance() : 0;
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load balance from disk for " + username + ": " + e.getMessage());
            return 0;
        }
    }

    public long loadBalanceFromDisk(UUID uuid) {

        for (PlayerData data : playerCache.values()) {
            if (data.hasUuid() && uuid.toString().equals(data.getUuid())) {
                return loadBalanceFromDisk(data.getUsername());
            }
        }

        return 0;
    }

    public List<PlayerData> getAllPlayersFromDisk() {
        List<PlayerData> players = new ArrayList<>();
        File[] files = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) return players;

        for (File file : files) {
            try (Reader reader = new FileReader(file)) {
                PlayerData data = GSON.fromJson(reader, PlayerData.class);
                if (data != null) {

                    String filenameUsername = file.getName().replace(".json", "");
                    if (data.getUsername() == null) {
                        data.setUsername(filenameUsername);
                    }
                    players.add(data);
                }
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to load player file " + file.getName() + ": " + e.getMessage());
            }
        }

        return players;
    }

    private PlayerData loadPlayerDataByUsername(String username) {
        String key = username.toLowerCase();
        File file = new File(playersFolder, key + ".json");
        if (!file.exists()) {
            return null;
        }

        try (Reader reader = new FileReader(file)) {
            PlayerData data = GSON.fromJson(reader, PlayerData.class);

            if (data != null && data.getUsername() == null) {
                data.setUsername(key);
            }
            return data;
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load player data for " + username + ": " + e.getMessage());
            return null;
        }
    }

    private void savePlayerData(PlayerData data) {
        String username = data.getUsername();
        if (username == null) {
            LOGGER.atWarning().log("Cannot save player data: username is null");
            return;
        }

        File file = new File(playersFolder, username + ".json");

        try (Writer writer = new FileWriter(file)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save player data for " + username + ": " + e.getMessage());
        }
    }

    private void loadAllPlayers() {
        File[] files = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) return;

        for (File file : files) {
            String filenameKey = file.getName().replace(".json", "").toLowerCase();

            PlayerData data = loadPlayerDataByUsername(filenameKey);
            if (data != null) {
                playerCache.put(filenameKey, data);
            }
        }
    }

    private void migrateFromUuidFiles() {
        File[] files = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) return;

        int migratedCount = 0;
        for (File file : files) {
            String filename = file.getName().replace(".json", "");

            if (isUuidFilename(filename)) {
                try (Reader reader = new FileReader(file)) {
                    PlayerData data = GSON.fromJson(reader, PlayerData.class);
                    if (data != null && data.getLastKnownName() != null) {
                        String newUsername = data.getLastKnownName().toLowerCase();
                        File newFile = new File(playersFolder, newUsername + ".json");

                        if (!newFile.exists()) {

                            data.setUsername(newUsername);

                            try (Writer writer = new FileWriter(newFile)) {
                                GSON.toJson(data, writer);
                            }

                            if (file.delete()) {
                                migratedCount++;
                                LOGGER.atInfo().log("Migrated player data: " + filename + " -> " + newUsername + ".json");
                            }
                        } else {

                            file.delete();
                            LOGGER.atInfo().log("Deleted duplicate UUID file: " + filename + " (username file already exists)");
                        }
                    }
                } catch (IOException e) {
                    LOGGER.atWarning().log("Failed to migrate player file " + file.getName() + ": " + e.getMessage());
                }
            }
        }

        if (migratedCount > 0) {
            LOGGER.atInfo().log("Migration complete: " + migratedCount + " player files migrated to username-based storage.");
        }
    }

    private boolean isUuidFilename(String filename) {
        if (filename.length() != 36) return false;

        return filename.charAt(8) == '-' &&
               filename.charAt(13) == '-' &&
               filename.charAt(18) == '-' &&
               filename.charAt(23) == '-';
    }

    public void saveAll() {
        LOGGER.atInfo().log("Saving all player data...");
        for (PlayerData data : playerCache.values()) {
            savePlayerData(data);
        }
        LOGGER.atInfo().log("Saved " + playerCache.size() + " player records.");
    }

    public void clearCache() {
        playerCache.clear();
    }
}
