package org.hytalehq.economy.migration.migrations;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.hytalehq.economy.migration.SchemaMigration;
import org.hytalehq.economy.migration.SchemaType;
import org.hytalehq.economy.migration.SchemaVersion;

public class GlobalPlayerDataMigration_1_0_0_to_1_1_0 implements SchemaMigration {

    @Override
    public SchemaType getSchemaType() {
        return SchemaType.GLOBAL_PLAYER_DATA;
    }

    @Override
    public SchemaVersion getFromVersion() {
        return SchemaVersion.INITIAL;
    }

    @Override
    public SchemaVersion getToVersion() {
        return new SchemaVersion(1, 1, 0);
    }

    @Override
    public boolean migrate(JsonObject data) {
        if (!data.has("ownedTags")) {
            data.add("ownedTags", new JsonArray());
        }

        return true;
    }

    @Override
    public String getDescription() {
        return "Add nametag fields (ownedTags, currentTag) to global player data";
    }
}
