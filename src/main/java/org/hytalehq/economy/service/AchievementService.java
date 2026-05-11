package org.hytalehq.economy.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.*;
import org.hytalehq.economy.migration.SchemaMigrationService;
import org.hytalehq.economy.migration.SchemaType;

import org.hytalehq.economy.integration.SkillsIntegration;

import java.io.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class AchievementService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static AchievementService instance;

    private final EconomyPlugin plugin;
    private final File achievementsFolder;
    private final ConcurrentHashMap<String, PlayerAchievementData> playerDataCache;
    private final Object saveLock = new Object();

    public AchievementService(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.achievementsFolder = new File(plugin.getDataFolder(), "achievements");
        this.playerDataCache = new ConcurrentHashMap<>();

        if (!achievementsFolder.exists()) {
            achievementsFolder.mkdirs();
        }

        instance = this;
        LOGGER.atInfo().log("AchievementService initialized.");
    }

    public static AchievementService getInstance() {
        return instance;
    }

    public void trackEvent(String username, String trigger) {
        AchievementsManager am = AchievementsManager.getInstance();
        if (am == null) return;

        String key = username.toLowerCase();
        PlayerAchievementData data = getPlayerData(key);
        List<Achievement> matchingAchievements = am.getAchievementsByTrigger(trigger);

        boolean anyProgress = false;

        for (Achievement achievement : matchingAchievements) {

            if (data.isUnlocked(achievement.getId())) {
                continue;
            }

            data.incrementProgress(achievement.getId());
            int current = data.getProgress(achievement.getId());
            anyProgress = true;

            if (current >= achievement.getRequired()) {
                unlockAchievement(username, achievement, data);
            }
        }

        if (anyProgress) {
            savePlayerData(key, data);
        }
    }

    private void unlockAchievement(String username, Achievement achievement, PlayerAchievementData data) {
        data.unlock(achievement.getId());

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();

        if (achievement.getPremiumCurrency() > 0 && gpdm != null) {
            gpdm.addPremiumBalance(username, achievement.getPremiumCurrency());
            gpdm.savePlayer(username);
        }

        NametagManager nm = NametagManager.getInstance();
        if (nm != null && gpdm != null) {
            for (Nametag tag : nm.getTagsForAchievement(achievement.getId())) {
                gpdm.addTag(username, tag.getId());
            }
        }

        LOGGER.atInfo().log("Player " + username + " unlocked achievement: " + achievement.getName());
    }

    public void grantCurrencyRewards(String username, Achievement achievement, Store<EntityStore> store) {
        if (achievement.getNormalCurrency() > 0) {
            PlayerDataManager pdm = plugin.getPlayerManager(store);
            if (pdm != null) {
                pdm.addBalance(username, achievement.getNormalCurrency());
            }
        }
    }

    public PlayerAchievementData getPlayerData(String username) {
        String key = username.toLowerCase();

        PlayerAchievementData data = playerDataCache.get(key);
        if (data != null) {
            return data;
        }

        data = loadPlayerData(key);
        if (data != null) {
            playerDataCache.put(key, data);
            return data;
        }

        data = new PlayerAchievementData();
        playerDataCache.put(key, data);
        return data;
    }

    private PlayerAchievementData loadPlayerData(String username) {
        File playerFile = new File(achievementsFolder, username + ".json");
        if (!playerFile.exists()) {
            return null;
        }

        try (Reader reader = new FileReader(playerFile)) {
            JsonObject jsonData = GSON.fromJson(reader, JsonObject.class);

            SchemaMigrationService sms = SchemaMigrationService.getInstance();
            if (sms != null && jsonData != null && sms.migratePlayerData(SchemaType.PLAYER_ACHIEVEMENT_DATA, jsonData)) {
                try (Writer writer = new FileWriter(playerFile)) {
                    GSON.toJson(jsonData, writer);
                }
            }

            return GSON.fromJson(jsonData, PlayerAchievementData.class);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load achievement data for " + username + ": " + e.getMessage());
            return null;
        }
    }

    public void savePlayerData(String username, PlayerAchievementData data) {
        File playerFile = new File(achievementsFolder, username.toLowerCase() + ".json");

        synchronized (saveLock) {
            try (Writer writer = new FileWriter(playerFile)) {
                GSON.toJson(data, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save achievement data for " + username + ": " + e.getMessage());
            }
        }
    }

    public void saveAll() {
        for (var entry : playerDataCache.entrySet()) {
            savePlayerData(entry.getKey(), entry.getValue());
        }
        LOGGER.atInfo().log("Saved achievement data for " + playerDataCache.size() + " players.");
    }

    public int getUnlockedCount(String username) {
        return getPlayerData(username.toLowerCase()).getUnlockedCount();
    }

    public boolean hasUnlocked(String username, String achievementId) {
        return getPlayerData(username.toLowerCase()).isUnlocked(achievementId);
    }

    public int getProgress(String username, String achievementId) {
        return getPlayerData(username.toLowerCase()).getProgress(achievementId);
    }

    public void checkStatAchievements(String username) {
        AchievementsManager am = AchievementsManager.getInstance();
        if (am == null) return;

        String key = username.toLowerCase();
        PlayerAchievementData data = getPlayerData(key);
        List<Achievement> statAchievements = am.getAchievementsByTrigger("stat_threshold");

        boolean anyProgress = false;

        for (Achievement achievement : statAchievements) {

            if (data.isUnlocked(achievement.getId())) {
                continue;
            }

            String statType = achievement.getStatType();
            if (statType == null) {
                continue;
            }

            long currentValue = getStatValue(username, statType);
            int required = achievement.getRequired();

            int progress = (int) Math.min(currentValue, Integer.MAX_VALUE);
            int previousProgress = data.getProgress(achievement.getId());

            if (progress != previousProgress) {
                data.setProgress(achievement.getId(), progress);
                anyProgress = true;
            }

            if (currentValue >= required) {
                unlockAchievement(username, achievement, data);
                anyProgress = true;
            }
        }

        if (anyProgress) {
            savePlayerData(key, data);
        }
    }

    public long getStatValue(String username, String statType) {

        StatsManager statsManager = StatsManager.getInstance();
        if (statsManager != null) {
            PlayerStats stats = statsManager.getCachedStats(username);
            if (stats != null) {
                StatType type = StatType.fromJsonKey(statType);
                if (type != null) {
                    return stats.getStatValue(type);
                }
            }
        }

        switch (statType) {
            case "balance_earned" -> {

                return 0;
            }
            case "balance_spent" -> {

                return 0;
            }
            case "playtime_minutes" -> {
                GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
                if (gpdm != null) {
                    GlobalPlayerData gpd = gpdm.getPlayer(username);
                    if (gpd != null) {
                        return gpd.getTotalPlaytimeWithSession();
                    }
                }
                return 0;
            }
            case "daily_streak" -> {
                GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
                if (gpdm != null) {
                    GlobalPlayerData gpd = gpdm.getPlayer(username);
                    if (gpd != null) {
                        return gpd.getDailyStreak();
                    }
                }
                return 0;
            }
            case "login" -> {

                return getPlayerData(username).getProgress("login_counter");
            }
            default -> {

                SkillsIntegration skills = SkillsIntegration.getInstance();
                if (skills != null && skills.isAvailable()) {
                    if (statType.startsWith("skill_level_")) {
                        String part = statType.substring("skill_level_".length());
                        return switch (part) {
                            case "highest" -> skills.getHighestSkillLevel(username);
                            case "lowest" -> skills.getLowestSkillLevel(username);
                            default -> skills.getSkillLevel(username, part);
                        };
                    }
                    if (statType.startsWith("skill_prestige_")) {
                        String part = statType.substring("skill_prestige_".length());
                        return switch (part) {
                            case "highest" -> skills.getHighestPrestige(username);
                            case "count" -> skills.getCountSkillsPrestiged(username);
                            default -> skills.getSkillPrestige(username, part);
                        };
                    }
                    if (statType.equals("skill_total_xp")) return skills.getTotalXPAllSkills(username);
                    if (statType.equals("skill_quest_tiers_total")) return skills.getTotalQuestTiers(username);
                }
                return 0;
            }
        }
    }

    public long getEffectiveProgress(String username, Achievement achievement) {
        if (achievement.isStatBased()) {
            return getStatValue(username, achievement.getStatType());
        } else {
            return getPlayerData(username.toLowerCase()).getProgress(achievement.getId());
        }
    }
}
