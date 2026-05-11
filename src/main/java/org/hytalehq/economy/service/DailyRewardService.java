package org.hytalehq.economy.service;

import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.data.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public class DailyRewardService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static DailyRewardService instance;

    private final EconomyPlugin plugin;

    public DailyRewardService(EconomyPlugin plugin) {
        this.plugin = plugin;
        instance = this;
        LOGGER.atInfo().log("DailyRewardService initialized.");
    }

    public static DailyRewardService getInstance() {
        return instance;
    }

    public boolean canClaim(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) return false;

        GlobalPlayerData data = gpdm.getOrCreatePlayer(username);
        long lastClaim = data.getLastDailyClaim();

        if (lastClaim == 0) {
            return true;
        }

        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        LocalDate lastClaimDate = Instant.ofEpochMilli(lastClaim)
            .atZone(ZoneId.systemDefault())
            .toLocalDate();

        return !today.equals(lastClaimDate);
    }

    public int getStreak(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) return 0;

        GlobalPlayerData data = gpdm.getOrCreatePlayer(username);
        return data.getDailyStreak();
    }

    public ClaimResult claimDaily(String username, Store<EntityStore> store) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        DailyRewardsManager drm = DailyRewardsManager.getInstance();
        PlayerDataManager pdm = plugin.getPlayerManager(store);

        if (gpdm == null || drm == null) {
            return new ClaimResult(false, "Rewards system not initialized", null);
        }

        GlobalPlayerData data = gpdm.getOrCreatePlayer(username);

        if (!canClaim(username)) {
            return new ClaimResult(false, "You've already claimed your daily reward today!", null);
        }

        long now = System.currentTimeMillis();
        long lastClaim = data.getLastDailyClaim();

        int newStreak;
        if (lastClaim == 0) {

            newStreak = 1;
        } else {
            LocalDate today = LocalDate.now(ZoneId.systemDefault());
            LocalDate lastClaimDate = Instant.ofEpochMilli(lastClaim)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

            if (lastClaimDate.equals(today.minusDays(1))) {
                newStreak = data.getDailyStreak() + 1;
            } else {
                newStreak = 1;
            }
        }

        DailyReward reward = drm.getRewardForDay(newStreak);
        if (reward == null) {
            LOGGER.atWarning().log("No reward found for day " + newStreak);
            return new ClaimResult(false, "No reward configured for day " + newStreak, null);
        }

        StringBuilder rewardMessage = new StringBuilder();

        if (reward.getNormalCurrency() > 0 && pdm != null) {
            pdm.addBalance(username, reward.getNormalCurrency());
            rewardMessage.append(plugin.getConfigManager().getConfig().currency.symbol)
                .append(reward.getNormalCurrency());
        }

        if (reward.getPremiumCurrency() > 0) {
            gpdm.addPremiumBalance(username, reward.getPremiumCurrency());
            if (rewardMessage.length() > 0) rewardMessage.append(" + ");
            rewardMessage.append(reward.getPremiumCurrency())
                .append(" ")
                .append(plugin.getConfigManager().getConfig().premiumCurrency.name);
        }

        data.setLastDailyClaim(now);
        data.setDailyStreak(newStreak);
        gpdm.savePlayer(username);

        String message = "Claimed " + reward.getName() + "!";
        if (rewardMessage.length() > 0) {
            message += " Received: " + rewardMessage;
        }

        LOGGER.atInfo().log("Player " + username + " claimed daily reward for day " + newStreak);

        return new ClaimResult(true, message, reward);
    }

    public DailyReward getNextReward(String username) {
        int currentStreak = getStreak(username);
        int nextDay = currentStreak + 1;

        if (canClaim(username)) {

            GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
            if (gpdm != null) {
                GlobalPlayerData data = gpdm.getOrCreatePlayer(username);
                long lastClaim = data.getLastDailyClaim();

                if (lastClaim > 0) {
                    LocalDate today = LocalDate.now(ZoneId.systemDefault());
                    LocalDate lastClaimDate = Instant.ofEpochMilli(lastClaim)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate();

                    if (!lastClaimDate.equals(today.minusDays(1))) {
                        nextDay = 1;
                    }
                }
            }
        }

        DailyRewardsManager drm = DailyRewardsManager.getInstance();
        return drm != null ? drm.getRewardForDay(nextDay) : null;
    }

    public record ClaimResult(boolean success, String message, DailyReward reward) {
        public boolean isSuccess() {
            return success;
        }
    }
}
