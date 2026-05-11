package org.hytalehq.economy.migration;

import org.hytalehq.economy.migration.migrations.AchievementsMigration_0_0_0_to_1_0_0;
import org.hytalehq.economy.migration.migrations.GlobalPlayerDataMigration_0_0_0_to_1_0_0;
import org.hytalehq.economy.migration.migrations.GlobalPlayerDataMigration_1_0_0_to_1_1_0;
import org.hytalehq.economy.migration.migrations.PlayerAchievementDataMigration_0_0_0_to_1_0_0;
import org.hytalehq.economy.migration.migrations.PlayerStatsMigration_0_0_0_to_1_0_0;

import java.util.*;

public class SchemaMigrationRegistry {

    private static SchemaMigrationRegistry instance;

    private final Map<SchemaType, TreeMap<SchemaVersion, SchemaMigration>> migrations;

    private final Map<SchemaType, SchemaVersion> currentVersions;

    public SchemaMigrationRegistry() {
        this.migrations = new EnumMap<>(SchemaType.class);
        this.currentVersions = new EnumMap<>(SchemaType.class);

        for (SchemaType type : SchemaType.values()) {
            migrations.put(type, new TreeMap<>());
        }

        registerAllMigrations();
        instance = this;
    }

    public static SchemaMigrationRegistry getInstance() {
        return instance;
    }

    public void register(SchemaMigration migration) {
        migrations.get(migration.getSchemaType())
            .put(migration.getFromVersion(), migration);

        SchemaVersion current = currentVersions.get(migration.getSchemaType());
        if (current == null || migration.getToVersion().compareTo(current) > 0) {
            currentVersions.put(migration.getSchemaType(), migration.getToVersion());
        }
    }

    public List<SchemaMigration> getMigrationsForUpgrade(SchemaType type, SchemaVersion from, SchemaVersion to) {
        List<SchemaMigration> result = new ArrayList<>();
        TreeMap<SchemaVersion, SchemaMigration> typeMigrations = migrations.get(type);

        SchemaVersion current = from;
        while (current.compareTo(to) < 0) {
            SchemaMigration migration = typeMigrations.get(current);
            if (migration == null) {
                break;
            }
            result.add(migration);
            current = migration.getToVersion();
        }

        return result;
    }

    public SchemaVersion getCurrentVersion(SchemaType type) {
        return currentVersions.getOrDefault(type, SchemaVersion.INITIAL);
    }

    private void registerAllMigrations() {

        register(new PlayerStatsMigration_0_0_0_to_1_0_0());
        register(new PlayerAchievementDataMigration_0_0_0_to_1_0_0());
        register(new GlobalPlayerDataMigration_0_0_0_to_1_0_0());
        register(new AchievementsMigration_0_0_0_to_1_0_0());

        register(new GlobalPlayerDataMigration_1_0_0_to_1_1_0());

        for (SchemaType type : SchemaType.values()) {
            if (!currentVersions.containsKey(type)) {
                currentVersions.put(type, SchemaVersion.INITIAL);
            }
        }
    }
}
