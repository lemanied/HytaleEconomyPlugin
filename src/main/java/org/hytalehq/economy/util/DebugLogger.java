package org.hytalehq.economy.util;

import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;

public class DebugLogger {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static boolean isDebugEnabled() {
        try {
            EconomyPlugin plugin = EconomyPlugin.getInstance();
            if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getConfig() == null) {
                return false;
            }
            return plugin.getConfigManager().getConfig().debugMode;
        } catch (Exception e) {
            return false;
        }
    }

    public static void log(String tag, String message) {
        if (isDebugEnabled()) {
            LOGGER.atInfo().log("[DEBUG][" + tag + "] " + message);
        }
    }

    public static void logTiming(String tag, String message, long startTimeNanos) {
        if (isDebugEnabled()) {
            long elapsed = (System.nanoTime() - startTimeNanos) / 1_000_000;
            LOGGER.atInfo().log("[DEBUG][" + tag + "] " + message + " (took " + elapsed + "ms)");
        }
    }

    public static void logAlways(String tag, String message) {
        LOGGER.atInfo().log("[DEBUG][" + tag + "] " + message);
    }

    public static void logThread(String tag, String context) {
        if (isDebugEnabled()) {
            LOGGER.atInfo().log("[DEBUG][" + tag + "] " + context + " - Thread: " + Thread.currentThread().getName());
        }
    }

    public static void logHtml(String tag, String html) {
        if (isDebugEnabled()) {
            String preview = html.length() > 500 ? html.substring(0, 500) + "... (truncated)" : html;
            LOGGER.atInfo().log("[DEBUG][" + tag + "] HTML length=" + html.length() + " chars, preview: " + preview.replace("\n", " "));
        }
    }
}
