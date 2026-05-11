package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.DailyReward;
import org.hytalehq.economy.service.DailyRewardService;

public class DailyRewardsPage {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    private PageBuilder page;

    public DailyRewardsPage() {
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        LOG.atInfo().log("Opening DailyRewardsPage for " + playerName);

        DailyRewardService drs = DailyRewardService.getInstance();
        if (drs == null) {
            LOG.atWarning().log("DailyRewardService not available");
            return;
        }

        int streak = drs.getStreak(username);
        boolean canClaim = drs.canClaim(username);
        DailyReward nextReward = drs.getNextReward(username);

        String html = buildHtml(streak, canClaim, nextReward);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("btn-claim", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    LOG.atInfo().log("Claiming daily reward for " + playerName);
                    DailyRewardService.ClaimResult result = drs.claimDaily(username, store);

                    playerRef.sendMessage(Message.raw(result.message()));

                    open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new RewardsMainMenu().open(playerRef, store, username, playerName);
                });

        page.open(store);
    }

    private String buildHtml(int streak, boolean canClaim, DailyReward nextReward) {
        String statusText = canClaim ? "Reward Available!" : "Already claimed today";
        String statusClass = canClaim ? "status-available" : "status-claimed";
        String streakText = "Current Streak: " + streak + " day" + (streak != 1 ? "s" : "");

        String rewardPreview = "";
        if (nextReward != null) {
            StringBuilder preview = new StringBuilder();
            preview.append("<div class=\"reward-name-row\"><p class=\"reward-name\">")
                .append(nextReward.getName()).append("</p></div>");

            if (nextReward.getNormalCurrency() > 0) {
                String symbol = EconomyPlugin.getInstance().getConfigManager().getConfig().currency.symbol;
                preview.append("<div class=\"reward-detail-row\"><p class=\"reward-detail\">")
                    .append(symbol).append(nextReward.getNormalCurrency()).append("</p></div>");
            }
            if (nextReward.getPremiumCurrency() > 0) {
                String gemName = EconomyPlugin.getInstance().getConfigManager().getConfig().premiumCurrency.name;
                preview.append("<div class=\"reward-detail-row\"><p class=\"reward-detail\">")
                    .append(nextReward.getPremiumCurrency()).append(" ").append(gemName).append("</p></div>");
            }
            rewardPreview = preview.toString();
        }

        String claimButtonStyle = canClaim ? "" : "opacity: 0.5;";

        return """
            <style>
                .page-container {
                    anchor-width: 480;
                    anchor-height: 400;
                }
                .content {
                    layout-mode: Top;
                }
                .status-row {
                    anchor-height: 36;
                }
                .streak-row {
                    anchor-height: 32;
                }
                .status-available {
                    font-size: 18;
                    text-align: center;
                    color: #55ff55;
                }
                .status-claimed {
                    font-size: 18;
                    text-align: center;
                    color: #ffaa00;
                }
                .streak-text {
                    font-size: 16;
                    text-align: center;
                    color: #ffffff;
                }
                .reward-section {
                    anchor-height: 90;
                    layout-mode: Top;
                }
                .reward-name {
                    font-size: 16;
                    text-align: center;
                    color: #ffdd55;
                }
                .reward-detail {
                    font-size: 14;
                    text-align: center;
                    color: #aaaaaa;
                }
                .reward-name-row {
                    anchor-height: 30;
                }
                .reward-detail-row {
                    anchor-height: 26;
                }
                .spacer {
                    anchor-height: 14;
                }
                .button-row {
                    anchor-height: 50;
                }
            </style>
            <div class="page-overlay">
                <div class="decorated-container page-container" data-hyui-title="Daily Rewards">
                    <div class="container-contents content">

                        <div class="status-row">
                            <p class="%STATUS_CLASS%">%STATUS_TEXT%</p>
                        </div>
                        <div class="streak-row">
                            <p class="streak-text">%STREAK_TEXT%</p>
                        </div>

                        <div class="spacer"></div>

                        <div class="reward-section">
                            %REWARD_PREVIEW%
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-claim">Claim Reward</button>
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-back">Back</button>
                        </div>

                    </div>
                </div>
            </div>
            """
            .replace("%STATUS_CLASS%", statusClass)
            .replace("%STATUS_TEXT%", statusText)
            .replace("%STREAK_TEXT%", streakText)
            .replace("%REWARD_PREVIEW%", rewardPreview)
            .replace("%CLAIM_STYLE%", claimButtonStyle);
    }
}
