package org.hytalehq.economy.migration.migrations;

import com.google.gson.JsonObject;
import org.hytalehq.economy.migration.SchemaMigration;
import org.hytalehq.economy.migration.SchemaType;
import org.hytalehq.economy.migration.SchemaVersion;

public class PlayerStatsMigration_0_0_0_to_1_0_0 implements SchemaMigration {

    @Override
    public SchemaType getSchemaType() {
        return SchemaType.PLAYER_STATS;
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

        ensureField(data, "blocksBroken", 0);
        ensureField(data, "blocksPlaced", 0);
        ensureField(data, "playersKilled", 0);
        ensureField(data, "mobsKilled", 0);
        ensureField(data, "deaths", 0);
        ensureField(data, "itemsCrafted", 0);
        ensureField(data, "distanceTravelled", 0);

        if (!data.has("uniqueEquipmentWorn")) {
            data.add("uniqueEquipmentWorn", new com.google.gson.JsonArray());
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
        return "Add version tracking and ensure all stat fields exist";
    }
}
