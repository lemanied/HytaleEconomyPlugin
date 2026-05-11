package org.hytalehq.economy.config;

import java.io.File;

public class ConfigPaths {

    public static final String DIR_CONFIG = "config";
    public static final String DIR_SHOP = "shop";
    public static final String DIR_REWARDS = "rewards";
    public static final String DIR_COSMETICS = "cosmetics";
    public static final String DIR_STORE = "store";
    public static final String DIR_ACHIEVEMENTS = "achievements";
    public static final String DIR_KITS = "kits";
    public static final String DIR_SKILLS = "skills";
    public static final String DIR_PLAYERS = "players";
    public static final String DIR_STATS = "stats";
    public static final String DIR_WORLDS = "worlds";
    public static final String DIR_AUTO_MESSENGER = "auto-messenger";

    public static final String CONFIG_MAIN = DIR_CONFIG + "/main.json";
    public static final String CONFIG_SHOP = DIR_SHOP + "/config.json";
    public static final String CONFIG_DAILY_REWARDS = DIR_REWARDS + "/daily.json";
    public static final String CONFIG_PLAYTIME_REWARDS = DIR_REWARDS + "/playtime.json";
    public static final String CONFIG_COSMETICS = DIR_COSMETICS + "/items.json";
    public static final String CONFIG_NAMETAGS = DIR_COSMETICS + "/nametags.json";
    public static final String CONFIG_LOOTCRATES = DIR_COSMETICS + "/lootcrates.json";
    public static final String CONFIG_STORE_RANKS = DIR_STORE + "/ranks.json";
    public static final String CONFIG_ACHIEVEMENTS = DIR_ACHIEVEMENTS + "/definitions.json";
    public static final String CONFIG_KITS = DIR_KITS + "/config.json";
    public static final String CONFIG_SKILLS = DIR_SKILLS + "/config.json";
    public static final String CONFIG_RANKS = "ranks.json";

    public static final String DATA_ACHIEVEMENTS_PLAYERS = DIR_ACHIEVEMENTS + "/players";
    public static final String DATA_KITS = DIR_KITS + "/data";
    public static final String DATA_SKILLS = DIR_SKILLS + "/data";
    public static final String DATA_GLOBAL_PLAYERS = DIR_PLAYERS + "/global";

    public static final String LEGACY_CONFIG = "config.json";
    public static final String LEGACY_SHOP = "shop.json";
    public static final String LEGACY_DAILY_REWARDS = "dailyrewards.json";
    public static final String LEGACY_PLAYTIME_REWARDS = "playtimerewards.json";
    public static final String LEGACY_COSMETICS = "cosmetics.json";
    public static final String LEGACY_NAMETAGS = "nametags.json";
    public static final String LEGACY_LOOTCRATES = "lootcrates.json";
    public static final String LEGACY_STORE_RANKS = "storeranks.json";
    public static final String LEGACY_ACHIEVEMENTS = "achievements.json";
    public static final String LEGACY_ACHIEVEMENTS_DIR = "achievements";
    public static final String LEGACY_KITS = "kits.json";
    public static final String LEGACY_KITS_DIR = "kits";
    public static final String LEGACY_SKILLS = "skills.json";
    public static final String LEGACY_SKILLS_DIR = "skills";
    public static final String LEGACY_GLOBAL_PLAYERS = "global_players";

    public static File getFile(File dataFolder, String path) {
        return new File(dataFolder, path);
    }

    public static File getDirectory(File dataFolder, String path) {
        File dir = new File(dataFolder, path);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static void ensureParentDirs(File dataFolder, String path) {
        File file = new File(dataFolder, path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }
}
