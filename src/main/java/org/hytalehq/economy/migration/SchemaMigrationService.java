package org.hytalehq.economy.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;

import java.io.*;
import java.util.List;
import org.hytalehq.economy.config.ConfigPaths;

public class SchemaMigrationService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String SCHEMA_VERSION_FIELD = "schemaVersion";

    private static SchemaMigrationService instance;

    private final EconomyPlugin plugin;
    private final SchemaMigrationRegistry registry;

    public SchemaMigrationService(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.registry = new SchemaMigrationRegistry();
        instance = this;
    }

    public static SchemaMigrationService getInstance() {
        return instance;
    }

    public void runGlobalMigrations() {
        LOGGER.atInfo().log("Checking for schema migrations...");

        migrateGlobalFile(SchemaType.CONFIG,
            ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_MAIN));

        migrateGlobalFile(SchemaType.ACHIEVEMENTS,
            ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_ACHIEVEMENTS));

        LOGGER.atInfo().log("Schema migration check complete.");
    }

    private void migrateGlobalFile(SchemaType type, File file) {
        if (!file.exists()) {
            return;
        }

        try {
            JsonObject data = loadJsonFile(file);
            if (data == null) {
                return;
            }

            SchemaVersion currentVersion = extractVersion(data, type);
            SchemaVersion targetVersion = registry.getCurrentVersion(type);

            if (currentVersion.compareTo(targetVersion) >= 0) {
                return;
            }

            List<SchemaMigration> migrationsToRun =
                registry.getMigrationsForUpgrade(type, currentVersion, targetVersion);

            if (migrationsToRun.isEmpty()) {

                data.addProperty(SCHEMA_VERSION_FIELD, targetVersion.toString());
                saveJsonFile(file, data);
                return;
            }

            LOGGER.atInfo().log("Migrating " + file.getName() + " from " +
                currentVersion + " to " + targetVersion);

            for (SchemaMigration migration : migrationsToRun) {
                if (migration.migrate(data)) {
                    LOGGER.atInfo().log("  Applied: " + migration.getDescription());
                } else {
                    LOGGER.atWarning().log("  Failed: " + migration.getDescription());
                    return;
                }
            }

            data.addProperty(SCHEMA_VERSION_FIELD, targetVersion.toString());
            saveJsonFile(file, data);

        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to migrate " + file.getName() + ": " + e.getMessage());
        }
    }

    public boolean migratePlayerData(SchemaType type, JsonObject data) {
        SchemaVersion currentVersion = extractVersion(data, type);
        SchemaVersion targetVersion = registry.getCurrentVersion(type);

        if (currentVersion.compareTo(targetVersion) >= 0) {
            return false;
        }

        List<SchemaMigration> migrationsToRun =
            registry.getMigrationsForUpgrade(type, currentVersion, targetVersion);

        for (SchemaMigration migration : migrationsToRun) {
            migration.migrate(data);
        }

        data.addProperty(SCHEMA_VERSION_FIELD, targetVersion.toString());
        return true;
    }

    private SchemaVersion extractVersion(JsonObject data, SchemaType type) {
        if (data.has(SCHEMA_VERSION_FIELD)) {
            return SchemaVersion.parse(data.get(SCHEMA_VERSION_FIELD).getAsString());
        }

        if (type == SchemaType.CONFIG && data.has("version")) {
            return SchemaVersion.parse(data.get("version").getAsString());
        }

        return SchemaVersion.UNVERSIONED;
    }

    private JsonObject loadJsonFile(File file) throws IOException {
        try (Reader reader = new FileReader(file)) {
            return GSON.fromJson(reader, JsonObject.class);
        }
    }

    private void saveJsonFile(File file, JsonObject data) throws IOException {
        try (Writer writer = new FileWriter(file)) {
            GSON.toJson(data, writer);
        }
    }

    public SchemaMigrationRegistry getRegistry() {
        return registry;
    }
}
