package org.hytalehq.economy.data;

public enum StatType {

    BLOCK_BROKEN("blocks_broken"),

    BLOCK_PLACED("blocks_placed"),

    PLAYER_KILLED("players_killed"),

    MOB_KILLED("mobs_killed"),

    DEATH("deaths"),

    ITEM_CRAFTED("items_crafted"),

    DISTANCE_MOVED("distance_travelled"),

    EQUIPMENT_WORN("equipment_worn");

    private final String jsonKey;

    StatType(String jsonKey) {
        this.jsonKey = jsonKey;
    }

    public String getJsonKey() {
        return jsonKey;
    }

    public static StatType fromJsonKey(String key) {
        for (StatType type : values()) {
            if (type.jsonKey.equals(key)) {
                return type;
            }
        }
        return null;
    }
}
