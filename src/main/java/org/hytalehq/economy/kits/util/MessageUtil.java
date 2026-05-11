package org.hytalehq.economy.kits.util;

import com.hypixel.hytale.server.core.Message;

import java.util.HashMap;
import java.util.Map;

public final class MessageUtil {

    private static final Map<Character, String> COLOR_TO_HEX = new HashMap<>();
    static {
        COLOR_TO_HEX.put('0', "#000000");
        COLOR_TO_HEX.put('1', "#0000AA");
        COLOR_TO_HEX.put('2', "#00AA00");
        COLOR_TO_HEX.put('3', "#00AAAA");
        COLOR_TO_HEX.put('4', "#AA0000");
        COLOR_TO_HEX.put('5', "#AA00AA");
        COLOR_TO_HEX.put('6', "#FFAA00");
        COLOR_TO_HEX.put('7', "#AAAAAA");
        COLOR_TO_HEX.put('8', "#555555");
        COLOR_TO_HEX.put('9', "#5555FF");
        COLOR_TO_HEX.put('a', "#55FF55");
        COLOR_TO_HEX.put('b', "#55FFFF");
        COLOR_TO_HEX.put('c', "#FF5555");
        COLOR_TO_HEX.put('d', "#FF55FF");
        COLOR_TO_HEX.put('e', "#FFFF55");
        COLOR_TO_HEX.put('f', "#FFFFFF");
    }

    private MessageUtil() {

    }

    public static Message colorize(String text) {
        if (text == null || text.isEmpty()) {
            return Message.raw("");
        }

        String color = null;
        String cleanText = text;

        for (int i = 0; i < text.length() - 1; i++) {
            if (text.charAt(i) == '&') {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (COLOR_TO_HEX.containsKey(code)) {
                    color = COLOR_TO_HEX.get(code);

                    cleanText = text.substring(0, i) + text.substring(i + 2);
                    break;
                }
            }
        }

        Message msg = Message.raw(cleanText);
        if (color != null) {
            msg = msg.color(color);
        }

        return msg;
    }
}
