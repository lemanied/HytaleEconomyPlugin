package org.hytalehq.economy.automessenger.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import org.hytalehq.economy.automessenger.model.*;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public class ConfigManager {

    private static final Logger LOGGER = Logger.getLogger(ConfigManager.class.getName());
    private static final String CONFIG_FILE_NAME = "config.json";

    private final File configFile;
    private final Gson gson;

    private boolean enabled;
    private boolean debugMode;
    private IntervalConfig intervals;
    private Map<AnnouncementType, AnnouncementConfig> announcements;
    private Map<String, String> placeholders;
    private FormattingConfig formatting;

    public ConfigManager(File dataFolder) {
        this.configFile = new File(dataFolder, CONFIG_FILE_NAME);
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.announcements = new HashMap<>();
        this.placeholders = new HashMap<>();
    }

    public void load() throws IOException {
        if (!configFile.exists()) {
            LOGGER.info("Configuration file not found. Creating default configuration...");
            createDefaultConfig();
        }

        try (FileReader reader = new FileReader(configFile)) {
            JsonObject root = gson.fromJson(reader, JsonObject.class);
            parseConfiguration(root);
            validate();
            LOGGER.info("Auto-messenger configuration loaded successfully");
        } catch (Exception e) {
            LOGGER.severe("Failed to load auto-messenger configuration: " + e.getMessage());
            LOGGER.warning("Using default configuration values due to load failure");
            useDefaults();
            LOGGER.info("Auto-messenger configuration loaded successfully (using defaults)");
        }
    }

    private void useDefaults() {
        enabled = true;
        debugMode = false;
        intervals = new IntervalConfig(300, 600);
        announcements.clear();
        placeholders.clear();
        formatting = new FormattingConfig("[Server] ", true);
    }

    public void reload() throws IOException {
        LOGGER.info("Reloading auto-messenger configuration...");
        load();
        LOGGER.info("Auto-messenger configuration reloaded successfully");
    }

    public void validate() {
        if (intervals == null || !intervals.isValid()) {
            LOGGER.warning("Invalid interval configuration. Using defaults (300-600 seconds)");
            intervals = new IntervalConfig(300, 600);
        }

        boolean hasEnabledType = announcements.values().stream()
            .anyMatch(AnnouncementConfig::isValid);

        if (!hasEnabledType) {
            LOGGER.warning("No valid announcement types enabled. Auto-messenger will not broadcast.");
        }

        for (Map.Entry<AnnouncementType, AnnouncementConfig> entry : announcements.entrySet()) {
            AnnouncementConfig config = entry.getValue();
            if (config.isEnabled() && !config.hasMessages()) {
                LOGGER.warning("Announcement type " + entry.getKey() + " is enabled but has no messages");
            }
        }
    }

    private void createDefaultConfig() throws IOException {
        if (!configFile.getParentFile().exists()) {
            configFile.getParentFile().mkdirs();
        }

        try {
            copyDefaultConfigFromResources();
            LOGGER.info("Default auto-messenger configuration copied from JAR resources");
            return;
        } catch (Exception e) {
            LOGGER.warning("Could not copy config from JAR resources, creating programmatic default: " + e.getMessage());
        }

        createProgrammaticDefault();
    }

    private void copyDefaultConfigFromResources() throws IOException {
        try (var inputStream = getClass().getResourceAsStream("/auto-messenger-config.json")) {
            if (inputStream == null) {
                throw new IOException("Resource not found: /auto-messenger-config.json");
            }

            java.nio.file.Files.copy(inputStream, configFile.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void createProgrammaticDefault() throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("version", "1.0.0");
        root.addProperty("enabled", true);
        root.addProperty("debugMode", false);

        JsonObject intervalsObj = new JsonObject();
        intervalsObj.addProperty("minSeconds", 30);
        intervalsObj.addProperty("maxSeconds", 30);
        root.add("intervals", intervalsObj);

        JsonObject announcementsObj = new JsonObject();

        JsonObject discordObj = new JsonObject();
        discordObj.addProperty("enabled", true);
        discordObj.add("messages", gson.toJsonTree(new String[]{
            "&b[Discord] &fJoin our community: &9https://discord.gg/hytalehq",
            "&b[Discord] &fChat with {online_players} players on Discord!",
            "&b[Discord] &fStay updated! Join: &9https://discord.gg/hytalehq",
            "&b[Discord] &fConnect with the community at &9https://discord.gg/hytalehq",
            "&b[Discord] &fJoin our Discord server today! &9https://discord.gg/hytalehq"
        }));
        announcementsObj.add("discord", discordObj);

        JsonObject storeObj = new JsonObject();
        storeObj.addProperty("enabled", true);
        storeObj.add("messages", gson.toJsonTree(new String[]{
            "&e[Store] &fSupport the server: &6https://hytalehq.org/",
            "&e[Store] &fCheck out ranks and perks: &6https://hytalehq.org/",
            "&e[Store] &fVisit our store: &6https://hytalehq.org/",
            "&e[Store] &fGet exclusive items at &6https://hytalehq.org/",
            "&e[Store] &fSupport us and get rewards! &6https://hytalehq.org/"
        }));
        announcementsObj.add("store", storeObj);

        JsonObject voteObj = new JsonObject();
        voteObj.addProperty("enabled", true);
        voteObj.add("messages", gson.toJsonTree(new String[]{
            "&a[Vote] &fVote for rewards: &2https://hytalehq.org/",
            "&a[Vote] &fHelp us grow! Vote: &2https://hytalehq.org/",
            "&a[Vote] &fEarn gems by voting: &2https://hytalehq.org/",
            "&a[Vote] &fVote daily at &2https://hytalehq.org/",
            "&a[Vote] &fSupport the server by voting! &2https://hytalehq.org/"
        }));
        announcementsObj.add("vote", voteObj);

        root.add("announcements", announcementsObj);

        JsonObject placeholdersObj = new JsonObject();
        placeholdersObj.addProperty("discord_link", "https://discord.gg/hytalehq");
        placeholdersObj.addProperty("store_link", "https://hytalehq.org/");
        placeholdersObj.addProperty("vote_link", "https://hytalehq.org/");
        root.add("placeholders", placeholdersObj);

        JsonObject formattingObj = new JsonObject();
        formattingObj.addProperty("prefix", "[Server] ");
        formattingObj.addProperty("clickableLinks", true);
        root.add("formatting", formattingObj);

        try (FileWriter writer = new FileWriter(configFile)) {
            gson.toJson(root, writer);
        }

        LOGGER.info("Default auto-messenger configuration created at: " + configFile.getAbsolutePath());
    }

    private void parseConfiguration(JsonObject root) {
        enabled = root.has("enabled") ? root.get("enabled").getAsBoolean() : true;
        debugMode = root.has("debugMode") ? root.get("debugMode").getAsBoolean() : false;

        if (root.has("intervals")) {
            JsonObject intervalsObj = root.getAsJsonObject("intervals");
            int minSeconds = intervalsObj.get("minSeconds").getAsInt();
            int maxSeconds = intervalsObj.get("maxSeconds").getAsInt();
            intervals = new IntervalConfig(minSeconds, maxSeconds);
        } else {
            intervals = new IntervalConfig(300, 600);
        }

        announcements.clear();
        if (root.has("announcements")) {
            JsonObject announcementsObj = root.getAsJsonObject("announcements");

            for (AnnouncementType type : AnnouncementType.values()) {
                String key = type.getKey();
                if (announcementsObj.has(key)) {
                    JsonObject typeObj = announcementsObj.getAsJsonObject(key);
                    AnnouncementConfig config = gson.fromJson(typeObj, AnnouncementConfig.class);
                    announcements.put(type, config);
                }
            }
        }

        placeholders.clear();
        if (root.has("placeholders")) {
            JsonObject placeholdersObj = root.getAsJsonObject("placeholders");
            for (String key : placeholdersObj.keySet()) {
                placeholders.put(key, placeholdersObj.get(key).getAsString());
            }
        }

        if (root.has("formatting")) {
            JsonObject formattingObj = root.getAsJsonObject("formatting");
            formatting = gson.fromJson(formattingObj, FormattingConfig.class);
        } else {
            formatting = new FormattingConfig("[Server] ", true);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public IntervalConfig getIntervals() {
        return intervals;
    }

    public Map<AnnouncementType, AnnouncementConfig> getAnnouncements() {
        return announcements;
    }

    public Map<String, String> getPlaceholders() {
        return placeholders;
    }

    public FormattingConfig getFormatting() {
        return formatting;
    }
}
