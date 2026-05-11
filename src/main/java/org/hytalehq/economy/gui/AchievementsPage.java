package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.Achievement;
import org.hytalehq.economy.data.AchievementsManager;
import org.hytalehq.economy.data.PlayerAchievementData;
import org.hytalehq.economy.service.AchievementService;

import java.util.*;

public class AchievementsPage {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    private PageBuilder page;

    public AchievementsPage() {
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        LOG.atInfo().log("Opening AchievementsPage for " + playerName);

        AchievementsManager am = AchievementsManager.getInstance();
        AchievementService as = AchievementService.getInstance();

        if (am == null || as == null) {
            LOG.atWarning().log("Achievement managers not available");
            return;
        }

        List<Achievement> achievements = am.getAllAchievements();
        PlayerAchievementData playerData = as.getPlayerData(username);

        String html = buildHtml(achievements, playerData, username);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new RewardsMainMenu().open(playerRef, store, username, playerName);
                });

        page.open(store);
    }

    private String buildHtml(List<Achievement> achievements, PlayerAchievementData playerData, String username) {
        AchievementService as = AchievementService.getInstance();
        int unlocked = playerData.getUnlockedCount();
        int total = achievements.size();
        String summaryText = "Achievements: " + unlocked + "/" + total + " unlocked";

        Map<String, List<Achievement>> grouped = new LinkedHashMap<>();
        for (Achievement achievement : achievements) {
            String category = achievement.getCategory() != null ? achievement.getCategory() : "General";
            grouped.computeIfAbsent(category, k -> new ArrayList<>()).add(achievement);
        }

        StringBuilder achievementsList = new StringBuilder();
        boolean firstCategory = true;
        for (Map.Entry<String, List<Achievement>> entry : grouped.entrySet()) {
            String category = entry.getKey();
            List<Achievement> categoryAchievements = entry.getValue();

            if (!firstCategory) {
                achievementsList.append("<div class=\"category-spacer\"></div>");
            }
            firstCategory = false;

            achievementsList.append("<div class=\"category-header\">")
                .append("<p class=\"category-title\">-- ").append(category).append(" --</p>")
                .append("</div>");

            for (Achievement achievement : categoryAchievements) {
                boolean isUnlocked = playerData.isUnlocked(achievement.getId());

                long current;
                if (as != null) {
                    current = as.getEffectiveProgress(username, achievement);
                } else {
                    current = playerData.getProgress(achievement.getId());
                }
                int required = achievement.getRequired();

                String statusText;
                String nameClass;
                String statusClass;

                if (isUnlocked) {
                    statusText = "[Unlocked]";
                    nameClass = "achievement-name-unlocked";
                    statusClass = "achievement-status-unlocked";
                } else {
                    statusText = formatProgress(achievement, current, required);
                    nameClass = "achievement-name-progress";
                    statusClass = "achievement-status-progress";
                }

                achievementsList.append("<div class=\"achievement-row\">")
                    .append("<div class=\"achievement-info\">")
                    .append("<div class=\"achievement-name-row\"><p class=\"").append(nameClass).append("\">")
                    .append(isUnlocked ? "* " : "").append(achievement.getName()).append("</p></div>")
                    .append("<div class=\"achievement-desc-row\"><p class=\"achievement-desc\">").append(achievement.getDescription()).append("</p></div>")
                    .append("</div>")
                    .append("<div class=\"achievement-status-col\"><p class=\"").append(statusClass).append("\">")
                    .append(statusText).append("</p></div>")
                    .append("</div>");
            }
        }

        return """
            <style>
                .page-container {
                    anchor-width: 600;
                    anchor-height: 520;
                }
                .content {
                    layout-mode: Top;
                }
                .summary-row {
                    anchor-height: 36;
                }
                .summary-text {
                    font-size: 16;
                    text-align: center;
                    color: #ffdd55;
                }
                .achievements-list {
                    flex-weight: 1;
                    layout-mode: TopScrolling;
                }
                .category-header {
                    anchor-height: 28;
                }
                .category-title {
                    font-size: 14;
                    color: #ffaa00;
                    text-align: center;
                }
                .category-spacer {
                    anchor-height: 8;
                }
                .achievement-row {
                    anchor-height: 60;
                    layout-mode: Left;
                }
                .achievement-info {
                    flex-weight: 1;
                    layout-mode: Top;
                }
                .achievement-status-col {
                    anchor-width: 110;
                    layout-mode: Right;
                }
                .achievement-name-row {
                    anchor-height: 28;
                }
                .achievement-desc-row {
                    anchor-height: 24;
                }
                .achievement-name-unlocked {
                    font-size: 15;
                    color: #55ff55;
                }
                .achievement-name-progress {
                    font-size: 15;
                    color: #ffffff;
                }
                .achievement-desc {
                    font-size: 12;
                    color: #888888;
                }
                .achievement-status-unlocked {
                    font-size: 14;
                    color: #55ff55;
                }
                .achievement-status-progress {
                    font-size: 14;
                    color: #aaaaaa;
                }
                .spacer {
                    anchor-height: 14;
                }
                .button-row {
                    anchor-height: 50;
                }
            </style>
            <div class="page-overlay">
                <div class="decorated-container page-container" data-hyui-title="Achievements">
                    <div class="container-contents content">

                        <div class="summary-row">
                            <p class="summary-text">%SUMMARY_TEXT%</p>
                        </div>

                        <div class="spacer"></div>

                        <div class="achievements-list">
                            %ACHIEVEMENTS_LIST%
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-back">Back</button>
                        </div>

                    </div>
                </div>
            </div>
            """
            .replace("%SUMMARY_TEXT%", summaryText)
            .replace("%ACHIEVEMENTS_LIST%", achievementsList.toString());
    }

    private String formatProgress(Achievement achievement, long current, int required) {
        if (!achievement.isStatBased()) {
            return formatNumber(current) + "/" + formatNumber(required);
        }

        String statType = achievement.getStatType();

        if ("playtime_minutes".equals(statType)) {
            return formatPlaytime(current) + "/" + formatPlaytime(required);
        }

        if (statType != null && statType.startsWith("skill_level_")) {
            return "Lv " + current + "/" + required;
        }

        if (statType != null && statType.startsWith("skill_prestige_")) {
            return "P " + current + "/" + required;
        }

        return formatNumber(current) + "/" + formatNumber(required);
    }

    private String formatPlaytime(long minutes) {
        if (minutes < 60) return minutes + "m";
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (remainingMinutes == 0) return hours + "h";
        return hours + "h " + remainingMinutes + "m";
    }

    private String formatNumber(long number) {
        if (number < 1000) {
            return String.valueOf(number);
        } else if (number < 1_000_000) {
            double k = number / 1000.0;
            if (k == (long) k) {
                return (long) k + "K";
            }
            return String.format("%.1fK", k);
        } else if (number < 1_000_000_000) {
            double m = number / 1_000_000.0;
            if (m == (long) m) {
                return (long) m + "M";
            }
            return String.format("%.1fM", m);
        } else {
            double b = number / 1_000_000_000.0;
            if (b == (long) b) {
                return (long) b + "B";
            }
            return String.format("%.1fB", b);
        }
    }
}
