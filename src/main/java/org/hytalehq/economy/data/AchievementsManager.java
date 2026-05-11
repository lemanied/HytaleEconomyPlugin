package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.migration.SchemaMigrationService;
import org.hytalehq.economy.migration.SchemaType;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.stream.Collectors;
import org.hytalehq.economy.config.ConfigPaths;

public class AchievementsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type ACHIEVEMENT_LIST_TYPE = new TypeToken<List<Achievement>>() {}.getType();

    private static AchievementsManager instance;

    private final EconomyPlugin plugin;
    private final File achievementsFile;
    private List<Achievement> achievements;

    public AchievementsManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_ACHIEVEMENTS);
        this.achievementsFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_ACHIEVEMENTS);
        this.achievements = new ArrayList<>();

        load();
        instance = this;
        LOGGER.atInfo().log("AchievementsManager loaded " + achievements.size() + " achievements.");
    }

    public static AchievementsManager getInstance() {
        return instance;
    }

    public List<Achievement> getAllAchievements() {
        return new ArrayList<>(achievements);
    }

    public Achievement getAchievement(String achievementId) {
        return achievements.stream()
            .filter(a -> a.getId().equals(achievementId))
            .findFirst()
            .orElse(null);
    }

    public List<Achievement> getAchievementsByTrigger(String trigger) {
        return achievements.stream()
            .filter(a -> a.getTrigger().equals(trigger))
            .collect(Collectors.toList());
    }

    public int getTotalCount() {
        return achievements.size();
    }

    private void load() {
        if (!achievementsFile.exists()) {
            saveDefaultAchievements();
            return;
        }

        try (Reader reader = new FileReader(achievementsFile)) {
            JsonElement root = GSON.fromJson(reader, JsonElement.class);

            if (root == null) {
                saveDefaultAchievements();
                return;
            }

            if (root.isJsonArray()) {

                JsonArray achievementsArray = root.getAsJsonArray();
                List<Achievement> loaded = GSON.fromJson(achievementsArray, ACHIEVEMENT_LIST_TYPE);
                if (loaded != null) {
                    this.achievements = loaded;
                }

                JsonObject wrapped = new JsonObject();
                wrapped.add("achievements", achievementsArray);
                runGlobalMigration(wrapped);

                save();
                LOGGER.atInfo().log("Converted achievements.json from legacy array to versioned format.");

            } else if (root.isJsonObject()) {

                JsonObject obj = root.getAsJsonObject();

                runGlobalMigration(obj);

                if (obj.has("achievements")) {
                    List<Achievement> loaded = GSON.fromJson(obj.getAsJsonArray("achievements"), ACHIEVEMENT_LIST_TYPE);
                    if (loaded != null) {
                        this.achievements = loaded;
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load achievements: " + e.getMessage());
            saveDefaultAchievements();
        }
    }

    private void runGlobalMigration(JsonObject data) {
        SchemaMigrationService sms = SchemaMigrationService.getInstance();
        if (sms != null) {
            if (sms.migratePlayerData(SchemaType.ACHIEVEMENTS, data)) {

                try (Writer writer = new FileWriter(achievementsFile)) {
                    GSON.toJson(data, writer);
                } catch (IOException e) {
                    LOGGER.atWarning().log("Failed to save migrated achievements: " + e.getMessage());
                }
            }
        }
    }

    private void saveDefaultAchievements() {

        try (InputStream is = plugin.getResource("achievements.json")) {
            if (is != null) {
                try (Reader reader = new InputStreamReader(is)) {
                    this.achievements = GSON.fromJson(reader, ACHIEVEMENT_LIST_TYPE);
                    save();
                    LOGGER.atInfo().log("Copied default achievements.json from resources.");
                    return;
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to copy achievements.json from resources: " + e.getMessage());
        }

        this.achievements = createDefaultAchievements();
        save();
        LOGGER.atInfo().log("Created default achievements.json.");
    }

    private List<Achievement> createDefaultAchievements() {
        List<Achievement> defaults = new ArrayList<>();

        Achievement firstLogin = new Achievement("first_login", "Welcome!",
            "Join the server for the first time", "login", 1);
        firstLogin.setNormalCurrency(500);
        firstLogin.setPremiumCurrency(5);
        defaults.add(firstLogin);

        Achievement veteran = new Achievement("veteran", "Veteran Player",
            "Login 30 times", "login", 30);
        veteran.setNormalCurrency(5000);
        veteran.setPremiumCurrency(50);
        defaults.add(veteran);

        defaults.add(createSkillAchievement("skill_first_steps", "First Steps",
            "Reach level 10 in any skill", "skill_level_highest", 10, 1000, 10));
        defaults.add(createSkillAchievement("skill_getting_serious", "Getting Serious",
            "Reach level 25 in any skill", "skill_level_highest", 25, 2500, 25));
        defaults.add(createSkillAchievement("skill_master", "Skill Master",
            "Reach level 50 in any skill", "skill_level_highest", 50, 10000, 100));
        defaults.add(createSkillAchievement("skill_well_rounded", "Well-Rounded",
            "Reach level 10 in all skills", "skill_level_lowest", 10, 5000, 50));
        defaults.add(createSkillAchievement("skill_jack_of_all_trades", "Jack of All Trades",
            "Reach level 25 in all skills", "skill_level_lowest", 25, 15000, 150));
        defaults.add(createSkillAchievement("skill_master_of_all", "Master of All",
            "Reach level 50 in all skills", "skill_level_lowest", 50, 50000, 500));

        defaults.add(createSkillAchievement("skill_prestige_initiate", "Prestige Initiate",
            "Prestige any skill for the first time", "skill_prestige_highest", 1, 5000, 50));
        defaults.add(createSkillAchievement("skill_prestige_veteran", "Prestige Veteran",
            "Prestige 4 different skills", "skill_prestige_count", 4, 15000, 150));
        defaults.add(createSkillAchievement("skill_prestige_legend", "Prestige Legend",
            "Prestige all 8 skills", "skill_prestige_count", 8, 30000, 300));
        defaults.add(createSkillAchievement("skill_prestige_elite", "Prestige Elite",
            "Reach prestige 5 in any skill", "skill_prestige_highest", 5, 25000, 250));
        defaults.add(createSkillAchievement("skill_prestige_ascended", "Prestige Ascended",
            "Reach prestige 10 in any skill", "skill_prestige_highest", 10, 50000, 500));

        defaults.add(createSkillAchievement("skill_xp_grinder", "XP Grinder",
            "Earn 10,000 total skill XP", "skill_total_xp", 10000, 2000, 20));
        defaults.add(createSkillAchievement("skill_xp_hoarder", "XP Hoarder",
            "Earn 100,000 total skill XP", "skill_total_xp", 100000, 10000, 100));
        defaults.add(createSkillAchievement("skill_xp_legend", "XP Legend",
            "Earn 1,000,000 total skill XP", "skill_total_xp", 1000000, 50000, 500));

        defaults.add(createSkillAchievement("skill_quest_beginner", "Quest Beginner",
            "Complete your first quest tier", "skill_quest_tiers_total", 1, 1000, 10));
        defaults.add(createSkillAchievement("skill_quest_completionist", "Quest Completionist",
            "Complete all 64 quest tiers", "skill_quest_tiers_total", 64, 100000, 1000));

        return defaults;
    }

    private Achievement createSkillAchievement(String id, String name, String description,
                                                String statType, int required,
                                                long normalCurrency, long premiumCurrency) {
        Achievement a = new Achievement(id, name, description, "stat_threshold", required);
        a.setStatType(statType);
        a.setCategory("Skills");
        a.setNormalCurrency(normalCurrency);
        a.setPremiumCurrency(premiumCurrency);
        return a;
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded achievements: " + achievements.size() + " achievements.");
    }

    public void save() {
        try (Writer writer = new FileWriter(achievementsFile)) {
            JsonObject root = new JsonObject();
            root.addProperty("schemaVersion", "1.0.0");
            root.add("achievements", GSON.toJsonTree(achievements, ACHIEVEMENT_LIST_TYPE));
            GSON.toJson(root, writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save achievements: " + e.getMessage());
        }
    }
}
