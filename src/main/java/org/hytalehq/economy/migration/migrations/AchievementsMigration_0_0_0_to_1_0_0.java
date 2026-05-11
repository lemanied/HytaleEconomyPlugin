package org.hytalehq.economy.migration.migrations;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.hytalehq.economy.migration.SchemaMigration;
import org.hytalehq.economy.migration.SchemaType;
import org.hytalehq.economy.migration.SchemaVersion;

import java.util.HashSet;
import java.util.Set;

public class AchievementsMigration_0_0_0_to_1_0_0 implements SchemaMigration {

    @Override
    public SchemaType getSchemaType() {
        return SchemaType.ACHIEVEMENTS;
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
        if (!data.has("achievements")) {
            return true;
        }

        JsonArray achievements = data.getAsJsonArray("achievements");

        Set<String> existingIds = new HashSet<>();
        for (JsonElement elem : achievements) {
            if (elem.isJsonObject() && elem.getAsJsonObject().has("id")) {
                existingIds.add(elem.getAsJsonObject().get("id").getAsString());
            }
        }

        for (JsonObject defaultAchievement : getDefaultAchievements()) {
            String id = defaultAchievement.get("id").getAsString();
            if (!existingIds.contains(id)) {
                achievements.add(defaultAchievement);
            }
        }

        return true;
    }

    private JsonObject[] getDefaultAchievements() {

        return new JsonObject[0];
    }

    @Override
    public String getDescription() {
        return "Add version tracking to achievements.json and merge missing defaults";
    }
}
