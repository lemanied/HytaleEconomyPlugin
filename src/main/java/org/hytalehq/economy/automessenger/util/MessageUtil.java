package org.hytalehq.economy.automessenger.util;

import com.hypixel.hytale.server.core.Message;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static final Pattern URL_PATTERN = Pattern.compile(
        "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)",
        Pattern.CASE_INSENSITIVE
    );

    private MessageUtil() {
    }

    public static Message format(String text) {
        if (text == null || text.isEmpty()) {
            return Message.raw("");
        }

        String color = null;

        for (int i = 0; i < text.length() - 1; i++) {
            if (text.charAt(i) == '&') {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (COLOR_TO_HEX.containsKey(code)) {
                    color = COLOR_TO_HEX.get(code);
                    break;
                }
            }
        }

        String cleanText = removeAllColorCodes(text);

        Message msg = createClickableMessage(cleanText);

        if (color != null) {
            msg = msg.color(color);
        }

        return msg;
    }

    private static String removeAllColorCodes(String text) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (c == '&' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));

                if (COLOR_TO_HEX.containsKey(code)) {
                    i++;
                    continue;
                }
            }

            result.append(c);
        }

        return result.toString();
    }

    private static Message createClickableMessage(String rawMessage) {
        Matcher matcher = URL_PATTERN.matcher(rawMessage);

        if (!matcher.find()) {
            return Message.raw(rawMessage);
        }

        matcher.reset();

        List<MessagePart> parts = new ArrayList<>();
        int lastEnd = 0;

        while (matcher.find()) {
            String url = matcher.group(1);
            int start = matcher.start(1);
            int end = matcher.end(1);

            if (start > lastEnd) {
                String textBefore = rawMessage.substring(lastEnd, start);
                parts.add(new MessagePart(textBefore, null));
            }

            parts.add(new MessagePart(url, url));
            lastEnd = end;
        }

        if (lastEnd < rawMessage.length()) {
            String textAfter = rawMessage.substring(lastEnd);
            parts.add(new MessagePart(textAfter, null));
        }

        return buildClickableMessage(parts);
    }

    private static Message buildClickableMessage(List<MessagePart> parts) {
        if (parts.isEmpty()) {
            return Message.raw("");
        }

        Message message = Message.empty();

        for (MessagePart part : parts) {
            if (part.url != null) {
                message = message.insert(Message.raw(part.text).link(part.url));
            } else {
                message = message.insert(Message.raw(part.text));
            }
        }

        return message;
    }

    private static class MessagePart {
        final String text;
        final String url;

        MessagePart(String text, String url) {
            this.text = text;
            this.url = url;
        }
    }
}
