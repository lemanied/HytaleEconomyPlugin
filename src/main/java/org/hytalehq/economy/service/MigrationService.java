package org.hytalehq.economy.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.GlobalPlayerData;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.PlayerAchievementData;

import java.io.*;
import java.util.*;

public class MigrationService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final EconomyPlugin plugin;
    private final File migrationMarkerFile;
    private int migratedPlayers = 0;
    private int migratedAchievements = 0;

    public MigrationService(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.migrationMarkerFile = new File(plugin.getDataFolder(), ".migration_complete");
    }

    public void runMigrationIfNeeded() {
        if (migrationMarkerFile.exists()) {
            LOGGER.atInfo().log("Migration already completed, skipping.");
            return;
        }

        LOGGER.atInfo().log("Checking for data to migrate...");

        boolean migrated = false;

        File oldPluginFolder = findOldRewardsPluginFolder();
        if (oldPluginFolder != null && oldPluginFolder.exists()) {
            LOGGER.atInfo().log("Found old rewards-plugin data at: " + oldPluginFolder.getAbsolutePath());
            migrated = migrateFromOldPlugin(oldPluginFolder) || migrated;
        }

        if (migrated) {
            LOGGER.atInfo().log("Migration completed: " + migratedPlayers + " players, " + migratedAchievements + " achievement records");
        } else {
            LOGGER.atInfo().log("No data found to migrate.");
        }

        try {
            migrationMarkerFile.createNewFile();
            try (Writer writer = new FileWriter(migrationMarkerFile)) {
                JsonObject marker = new JsonObject();
                marker.addProperty("migratedAt", System.currentTimeMillis());
                marker.addProperty("migratedPlayers", migratedPlayers);
                marker.addProperty("migratedAchievements", migratedAchievements);
                GSON.toJson(marker, writer);
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to create migration marker: " + e.getMessage());
        }
    }

    private File findOldRewardsPluginFolder() {
        File dataFolder = plugin.getDataFolder();
        File parentFolder = dataFolder.getParentFile();

        List<String> possibleNames = Arrays.asList(
            "rewards-plugin",
            "RewardsPlugin",
            "rewards",
            "Rewards",
            "HytaleHQRewards"
        );

        for (String name : possibleNames) {
            File candidate = new File(parentFolder, name);
            if (candidate.exists() && candidate.isDirectory()) {
                return candidate;
            }
        }

        File legacyFolder = new File(dataFolder, "legacy_rewards");
        if (legacyFolder.exists() && legacyFolder.isDirectory()) {
            return legacyFolder;
        }

        return null;
    }

    private boolean migrateFromOldPlugin(File oldFolder) {
        boolean migrated = false;

        File oldPlayersFolder = new File(oldFolder, "players");
        if (oldPlayersFolder.exists() && oldPlayersFolder.isDirectory()) {
            migrated = migratePlayerData(oldPlayersFolder) || migrated;
        }

        File oldGlobalPlayersFolder = new File(oldFolder, "global_players");
        if (oldGlobalPlayersFolder.exists() && oldGlobalPlayersFolder.isDirectory()) {
            migrated = migrateGlobalPlayerData(oldGlobalPlayersFolder) || migrated;
        }

        File oldAchievementsFolder = new File(oldFolder, "achievements");
        if (oldAchievementsFolder.exists() && oldAchievementsFolder.isDirectory()) {
            migrated = migrateAchievementData(oldAchievementsFolder) || migrated;
        }

        return migrated;
    }

    private boolean migratePlayerData(File playersFolder) {
        File[] playerFiles = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (playerFiles == null || playerFiles.length == 0) {
            return false;
        }

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) {
            LOGGER.atWarning().log("GlobalPlayerDataManager not available, skipping player migration");
            return false;
        }

        int count = 0;
        for (File playerFile : playerFiles) {
            try {
                String username = playerFile.getName().replace(".json", "").toLowerCase();

                JsonObject oldData;
                try (Reader reader = new FileReader(playerFile)) {
                    oldData = GSON.fromJson(reader, JsonObject.class);
                }

                if (oldData == null) continue;

                GlobalPlayerData playerData = gpdm.getOrCreatePlayer(username, username);

                if (oldData.has("dailyStreak") && playerData.getDailyStreak() == 0) {
                    playerData.setDailyStreak(oldData.get("dailyStreak").getAsInt());
                }
                if (oldData.has("lastDailyClaim") && playerData.getLastDailyClaim() == 0) {
                    playerData.setLastDailyClaim(oldData.get("lastDailyClaim").getAsLong());
                }

                if (oldData.has("totalPlaytimeMinutes") && playerData.getTotalPlaytimeMinutes() == 0) {
                    playerData.setTotalPlaytimeMinutes(oldData.get("totalPlaytimeMinutes").getAsLong());
                }

                if (oldData.has("playtimeMinutes") && playerData.getTotalPlaytimeMinutes() == 0) {
                    playerData.setTotalPlaytimeMinutes(oldData.get("playtimeMinutes").getAsLong());
                }

                if (oldData.has("claimedRewards") && oldData.get("claimedRewards").isJsonArray()) {
                    for (var element : oldData.getAsJsonArray("claimedRewards")) {
                        String rewardId = element.getAsString();
                        if (!playerData.hasClaimedReward(rewardId)) {
                            playerData.claimReward(rewardId);
                        }
                    }
                }

                gpdm.savePlayer(username);
                count++;
                LOGGER.atInfo().log("Migrated player data for: " + username);

            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to migrate player file " + playerFile.getName() + ": " + e.getMessage());
            }
        }

        migratedPlayers += count;
        LOGGER.atInfo().log("Migrated " + count + " player data files");
        return count > 0;
    }

    private boolean migrateGlobalPlayerData(File globalPlayersFolder) {
        File[] playerFiles = globalPlayersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (playerFiles == null || playerFiles.length == 0) {
            return false;
        }

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) {
            LOGGER.atWarning().log("GlobalPlayerDataManager not available, skipping global player migration");
            return false;
        }

        int count = 0;
        for (File playerFile : playerFiles) {
            try {
                String username = playerFile.getName().replace(".json", "").toLowerCase();

                GlobalPlayerData existingData = gpdm.getPlayer(username);
                if (existingData != null && existingData.getTotalPlaytimeMinutes() > 0) {

                    continue;
                }

                try (Reader reader = new FileReader(playerFile)) {
                    GlobalPlayerData oldData = GSON.fromJson(reader, GlobalPlayerData.class);
                    if (oldData != null) {

                        GlobalPlayerData newData = gpdm.getOrCreatePlayer(username, oldData.getLastKnownName() != null ? oldData.getLastKnownName() : username);

                        if (newData.getDailyStreak() == 0 && oldData.getDailyStreak() > 0) {
                            newData.setDailyStreak(oldData.getDailyStreak());
                        }
                        if (newData.getLastDailyClaim() == 0 && oldData.getLastDailyClaim() > 0) {
                            newData.setLastDailyClaim(oldData.getLastDailyClaim());
                        }
                        if (newData.getTotalPlaytimeMinutes() == 0 && oldData.getTotalPlaytimeMinutes() > 0) {
                            newData.setTotalPlaytimeMinutes(oldData.getTotalPlaytimeMinutes());
                        }

                        if (oldData.getClaimedRewardIds() != null) {
                            for (String rewardId : oldData.getClaimedRewardIds()) {
                                if (!newData.hasClaimedReward(rewardId)) {
                                    newData.claimReward(rewardId);
                                }
                            }
                        }

                        gpdm.savePlayer(username);
                        count++;
                        LOGGER.atInfo().log("Migrated global player data for: " + username);
                    }
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to migrate global player file " + playerFile.getName() + ": " + e.getMessage());
            }
        }

        migratedPlayers += count;
        LOGGER.atInfo().log("Migrated " + count + " global player data files");
        return count > 0;
    }

    private boolean migrateAchievementData(File achievementsFolder) {
        File[] achievementFiles = achievementsFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (achievementFiles == null || achievementFiles.length == 0) {
            return false;
        }

        AchievementService as = AchievementService.getInstance();
        if (as == null) {
            LOGGER.atWarning().log("AchievementService not available, skipping achievement migration");
            return false;
        }

        int count = 0;
        for (File achievementFile : achievementFiles) {
            try {
                String username = achievementFile.getName().replace(".json", "").toLowerCase();

                PlayerAchievementData existingData = as.getPlayerData(username);
                if (existingData.getUnlockedCount() > 0) {

                    continue;
                }

                try (Reader reader = new FileReader(achievementFile)) {
                    PlayerAchievementData oldData = GSON.fromJson(reader, PlayerAchievementData.class);
                    if (oldData != null) {

                        for (String achievementId : oldData.getProgressMap().keySet()) {
                            int progress = oldData.getProgress(achievementId);
                            if (progress > existingData.getProgress(achievementId)) {
                                existingData.setProgress(achievementId, progress);
                            }
                        }

                        for (String achievementId : oldData.getUnlocked()) {
                            if (!existingData.isUnlocked(achievementId)) {
                                existingData.unlock(achievementId);
                            }
                        }

                        as.savePlayerData(username, existingData);
                        count++;
                        LOGGER.atInfo().log("Migrated achievement data for: " + username);
                    }
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to migrate achievement file " + achievementFile.getName() + ": " + e.getMessage());
            }
        }

        migratedAchievements += count;
        LOGGER.atInfo().log("Migrated " + count + " achievement data files");
        return count > 0;
    }

    public void resetMigration() {
        if (migrationMarkerFile.exists()) {
            migrationMarkerFile.delete();
            LOGGER.atInfo().log("Migration marker reset. Next startup will attempt migration.");
        }
    }

    public boolean isMigrationComplete() {
        return migrationMarkerFile.exists();
    }
}
