package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.AchievementsManager;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.PlaytimeRewardsManager;
import org.hytalehq.economy.service.AchievementService;
import org.hytalehq.economy.service.DailyRewardService;

public class RewardsMainMenu {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    private static final String HTML = """
            <style>
                .menu-container {
                    anchor-width: 480;
                    anchor-height: 380;
                }
                .content {
                    layout-mode: Top;
                }
                .button-row {
                    anchor-height: 55;
                }
                .status-row {
                    anchor-height: 28;
                }
                .spacer {
                    anchor-height: 12;
                }
                .status-text {
                    color: #aaaaaa;
                    font-size: 14;
                    text-align: center;
                }
            </style>
            <div class="page-overlay">
                <div class="decorated-container menu-container" data-hyui-title="Rewards">
                    <div class="container-contents content">

                        <div class="button-row">
                            <button id="btn-daily">Daily Rewards</button>
                        </div>
                        <div class="status-row">
                            <p class="status-text">%DAILY_STATUS%</p>
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-playtime">Playtime Rewards</button>
                        </div>
                        <div class="status-row">
                            <p class="status-text">%PLAYTIME_STATUS%</p>
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-achievements">Achievements</button>
                        </div>
                        <div class="status-row">
                            <p class="status-text">%ACHIEVEMENTS_STATUS%</p>
                        </div>

                    </div>
                </div>
            </div>
            """;

    private PageBuilder page;

    public RewardsMainMenu() {

    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        LOG.atInfo().log("Opening RewardsMainMenu for " + playerName);

        String html = buildHtmlWithStatus(username);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("btn-daily", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    LOG.atInfo().log("Opening DailyRewardsPage for " + playerName);
                    new DailyRewardsPage().open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-playtime", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    LOG.atInfo().log("Opening PlaytimeRewardsPage for " + playerName);
                    new PlaytimeRewardsPage().open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-achievements", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    LOG.atInfo().log("Opening AchievementsPage for " + playerName);
                    new AchievementsPage().open(playerRef, store, username, playerName);
                });

        page.open(store);
    }

    private String buildHtmlWithStatus(String username) {
        String dailyStatus = getDailyStatus(username);
        String playtimeStatus = getPlaytimeStatus(username);
        String achievementsStatus = getAchievementsStatus(username);

        return HTML
            .replace("%DAILY_STATUS%", dailyStatus)
            .replace("%PLAYTIME_STATUS%", playtimeStatus)
            .replace("%ACHIEVEMENTS_STATUS%", achievementsStatus);
    }

    private String getDailyStatus(String username) {
        DailyRewardService drs = DailyRewardService.getInstance();
        if (drs == null) return "";

        int streak = drs.getStreak(username);
        boolean canClaim = drs.canClaim(username);

        if (canClaim) {
            return "Reward available! Streak: " + streak + " days";
        } else {
            return "Claimed today. Streak: " + streak + " days";
        }
    }

    private String getPlaytimeStatus(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        PlaytimeRewardsManager prm = PlaytimeRewardsManager.getInstance();
        if (gpdm == null || prm == null) return "";

        long totalMinutes = gpdm.getTotalPlaytime(username);
        long hours = totalMinutes / 60;
        int unclaimed = prm.getUnclaimedRewards(username).size();

        if (unclaimed > 0) {
            return hours + "h played - " + unclaimed + " reward(s) available!";
        } else {
            return hours + "h total playtime";
        }
    }

    private String getAchievementsStatus(String username) {
        AchievementService as = AchievementService.getInstance();
        AchievementsManager am = AchievementsManager.getInstance();
        if (as == null || am == null) return "";

        int unlocked = as.getUnlockedCount(username);
        int total = am.getTotalCount();

        return unlocked + "/" + total + " unlocked";
    }
}
