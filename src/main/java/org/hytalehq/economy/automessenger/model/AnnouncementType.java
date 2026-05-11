package org.hytalehq.economy.automessenger.model;

public enum AnnouncementType {
    DISCORD("discord"),
    STORE("store"),
    VOTE("vote"),
    CUSTOM("custom");

    private final String key;

    AnnouncementType(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public static AnnouncementType fromKey(String key) {
        if (key == null) {
            return null;
        }
        for (AnnouncementType type : values()) {
            if (type.key.equalsIgnoreCase(key)) {
                return type;
            }
        }
        return null;
    }
}
