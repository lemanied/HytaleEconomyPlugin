package org.hytalehq.economy.skills.util;

import com.hypixel.hytale.server.core.Message;

public class MessageUtil {

    public static Message colorize(String message) {
        String formatted = message
            .replace("&0", "\u00a70")
            .replace("&1", "\u00a71")
            .replace("&2", "\u00a72")
            .replace("&3", "\u00a73")
            .replace("&4", "\u00a74")
            .replace("&5", "\u00a75")
            .replace("&6", "\u00a76")
            .replace("&7", "\u00a77")
            .replace("&8", "\u00a78")
            .replace("&9", "\u00a79")
            .replace("&a", "\u00a7a")
            .replace("&b", "\u00a7b")
            .replace("&c", "\u00a7c")
            .replace("&d", "\u00a7d")
            .replace("&e", "\u00a7e")
            .replace("&f", "\u00a7f")
            .replace("&l", "\u00a7l")
            .replace("&m", "\u00a7m")
            .replace("&n", "\u00a7n")
            .replace("&o", "\u00a7o")
            .replace("&r", "\u00a7r");

        return Message.raw(formatted);
    }
}
