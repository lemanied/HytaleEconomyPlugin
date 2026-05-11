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
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.PlaytimeReward;
import org.hytalehq.economy.data.PlaytimeRewardsManager;

import java.util.List;

public class PlaytimeRewardsPage {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    private PageBuilder page;

    public PlaytimeRewardsPage() {
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, String username, String playerName) {
        LOG.atInfo().log("Opening PlaytimeRewardsPage for " + playerName);

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        PlaytimeRewardsManager prm = PlaytimeRewardsManager.getInstance();

        if (gpdm == null || prm == null) {
            LOG.atWarning().log("Playtime managers not available");
            return;
        }

        long totalMinutes = gpdm.getTotalPlaytime(username);
        List<PlaytimeReward> allRewards = prm.getRewardsSortedByRequirement();
        List<PlaytimeReward> unclaimedRewards = prm.getUnclaimedRewards(username);

        String html = buildHtml(totalMinutes, allRewards, unclaimedRewards, username);

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("btn-claim", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    LOG.atInfo().log("Claiming playtime rewards for " + playerName);
                    int claimed = claimAllAvailable(username, store);
                    if (claimed > 0) {
                        playerRef.sendMessage(Message.raw("Claimed " + claimed + " playtime reward(s)!"));
                    } else {
                        playerRef.sendMessage(Message.raw("No rewards available to claim."));
                    }

                    open(playerRef, store, username, playerName);
                })
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new RewardsMainMenu().open(playerRef, store, username, playerName);
                });

        page.open(store);
    }

    private int claimAllAvailable(String username, Store<EntityStore> store) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        PlaytimeRewardsManager prm = PlaytimeRewardsManager.getInstance();
        EconomyPlugin plugin = EconomyPlugin.getInstance();

        if (gpdm == null || prm == null || plugin == null) return 0;

        List<PlaytimeReward> unclaimed = prm.getUnclaimedRewards(username);
        int claimedCount = 0;

        for (PlaytimeReward reward : unclaimed) {

            gpdm.markRewardClaimed(username, reward.getId());

            if (reward.getNormalCurrency() > 0) {
                var pdm = plugin.getPlayerManager(store);
                if (pdm != null) {
                    pdm.addBalance(username, reward.getNormalCurrency());
                }
            }

            if (reward.getPremiumCurrency() > 0) {
                gpdm.addPremiumBalance(username, reward.getPremiumCurrency());
            }

            claimedCount++;
            LOG.atInfo().log("Player " + username + " claimed playtime reward: " + reward.getName());
        }

        if (claimedCount > 0) {
            gpdm.savePlayer(username);
        }

        return claimedCount;
    }

    private String buildHtml(long totalMinutes, List<PlaytimeReward> allRewards,
                             List<PlaytimeReward> unclaimed, String username) {
        long hours = totalMinutes / 60;
        long mins = totalMinutes % 60;
        String playtimeText = hours + "h " + mins + "m total playtime";

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();

        StringBuilder rewardsList = new StringBuilder();
        for (PlaytimeReward reward : allRewards) {
            boolean isClaimed = gpdm != null && gpdm.hasClaimedReward(username, reward.getId());
            boolean isAvailable = !isClaimed && totalMinutes >= reward.getRequiredMinutes();

            String statusIcon;
            String nameClass;
            String statusClass;
            if (isClaimed) {
                statusIcon = "[Claimed]";
                nameClass = "reward-name-claimed";
                statusClass = "reward-status-claimed";
            } else if (isAvailable) {
                statusIcon = "[Available!]";
                nameClass = "reward-name-available";
                statusClass = "reward-status-available";
            } else {
                statusIcon = "[" + reward.formatRequiredPlaytime() + "]";
                nameClass = "reward-name-locked";
                statusClass = "reward-status-locked";
            }

            rewardsList.append("<div class=\"reward-row\">")
                .append("<div class=\"reward-name-col\"><p class=\"").append(nameClass).append("\">")
                .append(reward.getName()).append("</p></div>")
                .append("<div class=\"reward-status-col\"><p class=\"").append(statusClass).append("\">")
                .append(statusIcon).append("</p></div>")
                .append("</div>");
        }

        String claimButtonText = unclaimed.isEmpty() ? "No Rewards Available" : "Claim " + unclaimed.size() + " Reward(s)";
        String claimButtonStyle = unclaimed.isEmpty() ? "opacity: 0.5;" : "";

        return """
            <style>
                .page-container {
                    anchor-width: 550;
                    anchor-height: 500;
                }
                .content {
                    layout-mode: Top;
                }
                .playtime-row {
                    anchor-height: 40;
                }
                .playtime-text {
                    font-size: 18;
                    text-align: center;
                    color: #55ffff;
                }
                .rewards-list {
                    flex-weight: 1;
                    layout-mode: TopScrolling;
                }
                .reward-row {
                    anchor-height: 36;
                    layout-mode: Left;
                }
                .reward-name-col {
                    flex-weight: 1;
                }
                .reward-status-col {
                    anchor-width: 130;
                    layout-mode: Right;
                }
                .reward-name-claimed {
                    font-size: 14;
                    color: #55ff55;
                }
                .reward-name-available {
                    font-size: 14;
                    color: #ffdd55;
                }
                .reward-name-locked {
                    font-size: 14;
                    color: #888888;
                }
                .reward-status-claimed {
                    font-size: 13;
                    color: #55ff55;
                }
                .reward-status-available {
                    font-size: 13;
                    color: #ffdd55;
                }
                .reward-status-locked {
                    font-size: 13;
                    color: #888888;
                }
                .spacer {
                    anchor-height: 14;
                }
                .button-row {
                    anchor-height: 50;
                }
            </style>
            <div class="page-overlay">
                <div class="decorated-container page-container" data-hyui-title="Playtime Rewards">
                    <div class="container-contents content">

                        <div class="playtime-row">
                            <p class="playtime-text">%PLAYTIME_TEXT%</p>
                        </div>

                        <div class="spacer"></div>

                        <div class="rewards-list">
                            %REWARDS_LIST%
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-claim">%CLAIM_TEXT%</button>
                        </div>

                        <div class="spacer"></div>

                        <div class="button-row">
                            <button id="btn-back">Back</button>
                        </div>

                    </div>
                </div>
            </div>
            """
            .replace("%PLAYTIME_TEXT%", playtimeText)
            .replace("%REWARDS_LIST%", rewardsList.toString())
            .replace("%CLAIM_TEXT%", claimButtonText)
            .replace("%CLAIM_STYLE%", claimButtonStyle);
    }
}
