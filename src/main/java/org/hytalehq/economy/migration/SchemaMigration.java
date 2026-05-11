package org.hytalehq.economy.migration;

import com.google.gson.JsonObject;

public interface SchemaMigration {

    SchemaType getSchemaType();

    SchemaVersion getFromVersion();

    SchemaVersion getToVersion();

    boolean migrate(JsonObject data);

    default String getDescription() {
        return getSchemaType().getKey() + " " + getFromVersion() + " -> " + getToVersion();
    }
}
