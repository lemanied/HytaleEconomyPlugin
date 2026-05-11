package org.hytalehq.economy.kits;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.kits.commands.KitAdminCommand;
import org.hytalehq.economy.kits.commands.KitCommand;
import org.hytalehq.economy.kits.commands.KitMenuCommand;
import org.hytalehq.economy.kits.model.KitConfig;
import org.hytalehq.economy.kits.persistence.JsonFileClaimStore;
import org.hytalehq.economy.kits.persistence.KitClaimStore;
import org.hytalehq.economy.kits.service.ClaimRuleService;
import org.hytalehq.economy.kits.service.ItemGrantService;
import org.hytalehq.economy.kits.service.KitService;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.*;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import org.hytalehq.economy.config.ConfigPaths;

public class KitsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final EconomyPlugin economyPlugin;
    private Gson gson;
    private KitConfig config;

    private KitClaimStore claimStore;
    private KitService kitService;
    private ClaimRuleService claimRuleService;
    private ItemGrantService itemGrantService;

    public KitsManager(EconomyPlugin economyPlugin) {
        this.economyPlugin = economyPlugin;
    }

    public void initialize() {
        gson = new GsonBuilder().setPrettyPrinting().create();

        LOGGER.atInfo().log("========================================");
        LOGGER.atInfo().log("Initializing Kits system...");
        LOGGER.atInfo().log("========================================");

        loadConfig();

        claimStore = new JsonFileClaimStore(this);
        LOGGER.atInfo().log("ClaimStore initialized");

        itemGrantService = new ItemGrantService(this);
        LOGGER.atInfo().log("ItemGrantService initialized");

        claimRuleService = new ClaimRuleService(this, claimStore, config);
        LOGGER.atInfo().log("ClaimRuleService initialized");

        kitService = new KitService(this, config, claimRuleService, itemGrantService);
        LOGGER.atInfo().log("KitService initialized");

        try {
            economyPlugin.getCommandRegistry().registerCommand(new KitCommand(this));
            economyPlugin.getCommandRegistry().registerCommand(new KitAdminCommand(this));
            economyPlugin.getCommandRegistry().registerCommand(new KitMenuCommand(this));
            LOGGER.atInfo().log("Kits commands registered: /kit, /kitadmin, /kitmenu");
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to register kits commands: " + e.getMessage());
        }

        LOGGER.atInfo().log("Kits system initialized.");
        LOGGER.atInfo().log("========================================");
    }

    public void shutdown() {
        LOGGER.atInfo().log("Kits system shutting down...");

        if (claimStore != null) {
            claimStore.saveAll();
        }

        LOGGER.atInfo().log("Kits system stopped.");
    }

    private void loadConfig() {

        ConfigPaths.ensureParentDirs(economyPlugin.getDataFolder(), ConfigPaths.CONFIG_KITS);
        File configFile = ConfigPaths.getFile(economyPlugin.getDataFolder(), ConfigPaths.CONFIG_KITS);

        if (!configFile.exists()) {
            try {
                configFile.getParentFile().mkdirs();
                var resourceStream = economyPlugin.getResource("kits.json");
                if (resourceStream != null) {
                    java.nio.file.Files.copy(resourceStream, configFile.toPath());
                    LOGGER.atInfo().log("Created default kits.json");
                } else {
                    LOGGER.atWarning().log("Default kits.json resource not found");
                }
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to create default kits config: " + e.getMessage());
            }
        }

        try (FileReader reader = new FileReader(configFile)) {

            JsonObject root = gson.fromJson(reader, JsonObject.class);

            if (root != null && root.has("starterKit") && !root.has("kits")) {

                config = migrateOldConfig(root);
                LOGGER.atInfo().log("Migrated old kits.json format (starterKit -> kits map)");

                saveMigratedConfig(configFile);
            } else {
                config = gson.fromJson(root, KitConfig.class);
                LOGGER.atInfo().log("Kits configuration loaded successfully");
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load kits config: " + e.getMessage());
            config = KitConfig.createDefault();
        }

        if (config.getKits() == null || config.getKits().isEmpty()) {
            LOGGER.atWarning().log("No kits defined in config, using defaults");
            config = KitConfig.createDefault();
        }

        LOGGER.atInfo().log("Loaded " + config.getKits().size() + " kit(s)");
    }

    private KitConfig migrateOldConfig(JsonObject root) {
        JsonElement starterKitEl = root.get("starterKit");

        root.remove("starterKit");
        root.remove("permissions");

        JsonObject kitsMap = new JsonObject();
        kitsMap.add("starter", starterKitEl);
        root.add("kits", kitsMap);

        return gson.fromJson(root, KitConfig.class);
    }

    private void saveMigratedConfig(File configFile) {
        try (FileWriter writer = new FileWriter(configFile)) {
            gson.toJson(config, writer);
            LOGGER.atInfo().log("Saved migrated kits.json");
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save migrated kits config: " + e.getMessage());
        }
    }

    public void reload() {
        loadConfig();

        claimRuleService = new ClaimRuleService(this, claimStore, config);
        kitService = new KitService(this, config, claimRuleService, itemGrantService);
        LOGGER.atInfo().log("Reloaded kits: " + config.getKits().size() + " kit(s).");
    }

    public HytaleLogger getLogger() {
        return LOGGER;
    }

    public Gson getGson() {
        return gson;
    }

    public KitConfig getKitConfig() {
        return config;
    }

    public KitService getKitService() {
        return kitService;
    }

    public ClaimRuleService getClaimRuleService() {
        return claimRuleService;
    }

    public EconomyPlugin getEconomyPlugin() {
        return economyPlugin;
    }

    public Path getDataDirectory() {
        return ConfigPaths.getDirectory(economyPlugin.getDataFolder(), ConfigPaths.DATA_KITS).toPath();
    }
}
