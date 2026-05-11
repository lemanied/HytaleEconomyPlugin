package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;

import java.io.*;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RankDataManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DEFAULT_RANK = "default";

    private static RankDataManager instance;

    private final EconomyPlugin plugin;
    private final File ranksFile;
    private final Map<String, String> ranks;
    private final Object saveLock = new Object();

    public RankDataManager(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.ranksFile = new File(plugin.getDataFolder(), "ranks.json");
        this.ranks = new ConcurrentHashMap<>();

        load();
        instance = this;
        LOGGER.atInfo().log("RankDataManager initialized with " + ranks.size() + " player ranks.");
    }

    public static RankDataManager getInstance() {
        return instance;
    }

    public String getRank(String username) {
        String rank = ranks.get(username.toLowerCase());
        return rank != null ? rank : DEFAULT_RANK;
    }

    @Deprecated
    public String getRank(UUID uuid) {

        String username = findUsernameByUuid(uuid);
        if (username != null) {
            return getRank(username);
        }
        return DEFAULT_RANK;
    }

    private String findUsernameByUuid(UUID uuid) {
        if (uuid == null) return null;
        String uuidStr = uuid.toString();

        File worldsFolder = new File(plugin.getDataFolder(), "worlds");
        if (!worldsFolder.exists()) {
            return null;
        }

        File[] worldDirs = worldsFolder.listFiles(File::isDirectory);
        if (worldDirs == null) {
            return null;
        }

        for (File worldDir : worldDirs) {
            File playersFolder = new File(worldDir, "players");
            if (!playersFolder.exists()) {
                continue;
            }

            File[] playerFiles = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
            if (playerFiles == null) {
                continue;
            }

            for (File playerFile : playerFiles) {
                try (Reader reader = new FileReader(playerFile)) {
                    Map<String, Object> data = GSON.fromJson(reader, new TypeToken<Map<String, Object>>() {}.getType());
                    if (data != null) {
                        String fileUuid = (String) data.get("uuid");
                        if (uuidStr.equals(fileUuid)) {

                            String username = (String) data.get("username");
                            if (username != null) {
                                return username.toLowerCase();
                            }

                            return playerFile.getName().replace(".json", "").toLowerCase();
                        }
                    }
                } catch (IOException e) {

                }
            }
        }

        return null;
    }

    public void setRank(String username, String rank) {
        String key = username.toLowerCase();
        if (rank == null || rank.equalsIgnoreCase(DEFAULT_RANK)) {
            ranks.remove(key);
        } else {
            ranks.put(key, rank);
        }
        save();
        LOGGER.atInfo().log("Set rank for " + username + " to " + rank);
    }

    @Deprecated
    public void setRank(UUID uuid, String rank) {
        String username = findUsernameByUuid(uuid);
        if (username != null) {
            setRank(username, rank);
        } else {
            LOGGER.atWarning().log("setRank(UUID): Could not find username for UUID " + uuid);
        }
    }

    public boolean hasRank(String username, String rank) {
        return getRank(username).equalsIgnoreCase(rank);
    }

    @Deprecated
    public boolean hasRank(UUID uuid, String rank) {
        String username = findUsernameByUuid(uuid);
        if (username != null) {
            return hasRank(username, rank);
        }
        return false;
    }

    public void removeRank(String username) {
        ranks.remove(username.toLowerCase());
        save();
        LOGGER.atInfo().log("Removed rank for " + username + " (reset to default)");
    }

    @Deprecated
    public void removeRank(UUID uuid) {
        String username = findUsernameByUuid(uuid);
        if (username != null) {
            removeRank(username);
        } else {
            LOGGER.atWarning().log("removeRank(UUID): Could not find username for UUID " + uuid);
        }
    }

    public void reload() {
        synchronized (saveLock) {
            ranks.clear();
            load();
            LOGGER.atInfo().log("Reloaded ranks: " + ranks.size() + " player ranks.");
        }
    }

    private void load() {
        if (!ranksFile.exists()) {
            return;
        }

        Map<String, String> uuidToUsername = buildUuidToUsernameMapping();

        try (Reader reader = new FileReader(ranksFile)) {
            Type mapType = new TypeToken<Map<String, String>>() {}.getType();
            Map<String, String> loaded = GSON.fromJson(reader, mapType);
            if (loaded != null) {
                int migratedCount = 0;
                for (Map.Entry<String, String> entry : loaded.entrySet()) {
                    String key = entry.getKey();
                    String rank = entry.getValue();

                    if (isUuidKey(key)) {

                        String username = uuidToUsername.get(key);
                        if (username != null) {

                            ranks.put(username, rank);
                            migratedCount++;
                            LOGGER.atInfo().log("Migrated rank entry: UUID " + key + " -> username " + username + " (rank: " + rank + ")");
                        } else {

                            LOGGER.atInfo().log("Skipping legacy UUID rank entry: " + key + " (player not found, will be re-added on next use)");
                        }
                    } else {

                        ranks.put(key.toLowerCase(), rank);
                    }
                }
                if (migratedCount > 0) {
                    LOGGER.atInfo().log("Migrated " + migratedCount + " rank entries from UUID to username.");

                    save();
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load ranks: " + e.getMessage());
        }
    }

    private Map<String, String> buildUuidToUsernameMapping() {
        Map<String, String> mapping = new HashMap<>();

        File worldsFolder = new File(plugin.getDataFolder(), "worlds");
        if (!worldsFolder.exists()) {
            return mapping;
        }

        File[] worldDirs = worldsFolder.listFiles(File::isDirectory);
        if (worldDirs == null) {
            return mapping;
        }

        for (File worldDir : worldDirs) {
            File playersFolder = new File(worldDir, "players");
            if (!playersFolder.exists()) {
                continue;
            }

            File[] playerFiles = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
            if (playerFiles == null) {
                continue;
            }

            for (File playerFile : playerFiles) {
                try (Reader reader = new FileReader(playerFile)) {

                    Map<String, Object> data = GSON.fromJson(reader, new TypeToken<Map<String, Object>>() {}.getType());
                    if (data != null) {
                        String uuid = (String) data.get("uuid");
                        String username = (String) data.get("username");

                        if (username == null) {
                            String lastKnownName = (String) data.get("lastKnownName");
                            if (lastKnownName != null) {
                                username = lastKnownName.toLowerCase();
                            }
                        }

                        if (uuid != null && username != null) {
                            mapping.put(uuid, username.toLowerCase());
                        }
                    }
                } catch (IOException e) {

                }
            }
        }

        LOGGER.atInfo().log("Built UUID to username mapping with " + mapping.size() + " entries.");
        return mapping;
    }

    private boolean isUuidKey(String key) {
        if (key.length() != 36) return false;
        return key.charAt(8) == '-' &&
               key.charAt(13) == '-' &&
               key.charAt(18) == '-' &&
               key.charAt(23) == '-';
    }

    public void save() {
        synchronized (saveLock) {
            try (Writer writer = new FileWriter(ranksFile)) {
                GSON.toJson(ranks, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save ranks: " + e.getMessage());
            }
        }
    }
}
