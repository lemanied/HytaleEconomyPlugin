package org.hytalehq.economy.data;

public record StatEvent(
    String username,
    StatType type,
    long value,
    long timestamp
) {

    public static StatEvent single(String username, StatType type) {
        return new StatEvent(username.toLowerCase(), type, 1, System.currentTimeMillis());
    }

    public static StatEvent withValue(String username, StatType type, long value) {
        return new StatEvent(username.toLowerCase(), type, value, System.currentTimeMillis());
    }
}
