package org.hytalehq.economy.migration.migrations;

import com.google.gson.JsonObject;
import org.hytalehq.economy.migration.SchemaMigration;
import org.hytalehq.economy.migration.SchemaType;
import org.hytalehq.economy.migration.SchemaVersion;

public class GlobalPlayerDataMigration_0_0_0_to_1_0_0 implements SchemaMigration {

    @Override
    public SchemaType getSchemaType() {
        return SchemaType.GLOBAL_PLAYER_DATA;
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

        ensureField(data, "premiumBalance", 0);
        ensureField(data, "totalPremiumEarned", 0);
        ensureField(data, "totalPremiumSpent", 0);

        ensureField(data, "totalPlaytimeMinutes", 0);

        ensureField(data, "lastDailyClaim", 0);
        ensureField(data, "dailyStreak", 0);

        if (!data.has("claimedRewardIds")) {
            data.add("claimedRewardIds", new com.google.gson.JsonArray());
        }

        return true;
    }

    private void ensureField(JsonObject data, String field, long defaultValue) {
        if (!data.has(field)) {
            data.addProperty(field, defaultValue);
        }
    }

    @Override
    public String getDescription() {
        return "Add version tracking and ensure global player data fields exist";
    }
}
