package org.hytalehq.economy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.config.models.ConfigData;
import org.hytalehq.economy.config.models.PremiumCurrencyConfig;
import org.hytalehq.economy.EconomyPlugin;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class ConfigManager {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final EconomyPlugin plugin;
    private final File configFile;
    private ConfigData configData;

    public ConfigManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_MAIN);
        this.configFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_MAIN);
    }

    public void load() {
        if (!configFile.exists()) {
            saveDefaultConfig();
        }

        try (Reader reader = new FileReader(configFile)) {
            configData = GSON.fromJson(reader, ConfigData.class);
            LOGGER.atInfo().log("Configuration loaded successfully.");

            if (migrateConfig()) {
                save();
                LOGGER.atInfo().log("Configuration migrated to latest version.");
            }
        } catch (IOException e) {
            LOGGER.atInfo().log("Failed to load configuration: " + e.getMessage());
        }
    }

    private boolean migrateConfig() {
        boolean migrated = false;

        if (configData.premiumCurrency == null) {
            configData.premiumCurrency = new PremiumCurrencyConfig();
            LOGGER.atInfo().log("Added missing premiumCurrency config section with defaults.");
            migrated = true;
        }

        if (migrated) {
            configData.version = "2.1.0";
        }

        return migrated;
    }

    public void save() {
        try (Writer writer = new FileWriter(configFile)) {
            GSON.toJson(configData, writer);
        } catch (IOException e) {
            LOGGER.atInfo().log("Failed to save configuration: " + e.getMessage());
        }
    }

    private void saveDefaultConfig() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        try (InputStream inputStream = plugin.getResource("config.json")) {
            if (inputStream == null) {
                LOGGER.atInfo().log("Default config.json not found in resources.");
                return;
            }
            Files.copy(inputStream, configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            LOGGER.atInfo().log("Default configuration saved to " + configFile.getPath());
        } catch (IOException e) {
            LOGGER.atInfo().log("Failed to save default configuration: " + e.getMessage());
        }
    }

    public ConfigData getConfig() {
        return configData;
    }

    public void saveConfig() {
        save();
    }

    public void reloadConfig() {
        load();
        LOGGER.atInfo().log("Configuration reloaded.");
    }
}
