package org.hytalehq.economy.migration.migrations;

import com.google.gson.JsonObject;
import org.hytalehq.economy.migration.SchemaMigration;
import org.hytalehq.economy.migration.SchemaType;
import org.hytalehq.economy.migration.SchemaVersion;

public class PlayerAchievementDataMigration_0_0_0_to_1_0_0 implements SchemaMigration {

    @Override
    public SchemaType getSchemaType() {
        return SchemaType.PLAYER_ACHIEVEMENT_DATA;
    }

    @Override
    public SchemaVersion getFromVersion() {
        return SchemaVersion.UNVERSIONED;
    }

    @Override
    public SchemaVersion getToVersion() {
        return SchemaVersion.INITIAL;
    }

    @Override
    public boolean migrate(JsonObject data) {

        if (!data.has("progress")) {
            data.add("progress", new JsonObject());
        }

        if (!data.has("unlocked")) {
            data.add("unlocked", new com.google.gson.JsonArray());
        }

        return true;
    }

    @Override
    public String getDescription() {
        return "Add version tracking and ensure achievement data fields exist";
    }
}
