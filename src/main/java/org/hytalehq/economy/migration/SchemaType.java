package org.hytalehq.economy.migration;

public enum SchemaType {
    CONFIG("config"),
    PLAYER_STATS("player_stats"),
    PLAYER_ACHIEVEMENT_DATA("player_achievement_data"),
    GLOBAL_PLAYER_DATA("global_player_data"),
    ACHIEVEMENTS("achievements");

    private final String key;

    SchemaType(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }
}
