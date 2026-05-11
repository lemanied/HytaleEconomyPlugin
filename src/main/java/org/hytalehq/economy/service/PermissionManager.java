package org.hytalehq.economy.service;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.RankConfig;
import org.hytalehq.economy.data.GlobalPlayerData;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.RankDataManager;

import java.util.*;

public class PermissionManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static PermissionManager instance;

    private EconomyPlugin plugin;
    private List<String> rankPriorityOrder;

    public PermissionManager() {
        instance = this;
    }

    public void initialize(EconomyPlugin plugin) {
        this.plugin = plugin;

        Map<String, RankConfig> ranks = plugin.getConfigManager().getConfig().ranks;
        this.rankPriorityOrder = ranks.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue().priority, a.getValue().priority))
                .map(Map.Entry::getKey)
                .toList();

        LOGGER.atInfo().log("PermissionManager initialized with rank priority: " + rankPriorityOrder);
    }

    public static PermissionManager getInstance() {
        if (instance == null) {
            instance = new PermissionManager();
        }
        return instance;
    }

    public String getEffectiveRank(UUID playerUuid) {
        Map<String, RankConfig> ranks = plugin.getConfigManager().getConfig().ranks;

        for (String rankName : rankPriorityOrder) {
            RankConfig rankConfig = ranks.get(rankName);
            if (rankConfig != null && rankConfig.permission != null) {
                if (hasPermission(playerUuid, rankConfig.permission)) {
                    return rankName;
                }
            }
        }

        RankDataManager rdm = RankDataManager.getInstance();
        String storedRank = rdm != null ? rdm.getRank(playerUuid) : "default";
        if (storedRank != null && ranks.containsKey(storedRank)) {
            return storedRank;
        }

        return "default";
    }

    @Deprecated
    public String getEffectiveRank(UUID playerUuid, String worldId) {
        return getEffectiveRank(playerUuid);
    }

    public boolean hasPermission(UUID playerUuid, String permission) {
        if (playerUuid == null || permission == null) return false;

        try {
            return PermissionsModule.get().hasPermission(playerUuid, permission);
        } catch (Exception e) {

            return hasPermissionByStoredRank(playerUuid, permission);
        }
    }

    private boolean hasPermissionByStoredRank(UUID playerUuid, String permission) {
        RankDataManager rdm = RankDataManager.getInstance();
        String storedRank = rdm != null ? rdm.getRank(playerUuid) : "default";

        Map<String, RankConfig> ranks = plugin.getConfigManager().getConfig().ranks;

        int playerRankIndex = rankPriorityOrder.indexOf(storedRank);
        if (playerRankIndex >= 0) {
            for (int i = playerRankIndex; i < rankPriorityOrder.size(); i++) {
                String rank = rankPriorityOrder.get(i);
                RankConfig rankConfig = ranks.get(rank);
                if (rankConfig != null && permission.equals(rankConfig.permission)) {
                    return true;
                }
            }
        }

        return false;
    }

    @Deprecated
    public boolean hasPermission(UUID playerUuid, String worldId, String permission) {
        return hasPermission(playerUuid, permission);
    }

    public RankConfig getRankConfig(UUID playerUuid) {
        String effectiveRank = getEffectiveRank(playerUuid);
        Map<String, RankConfig> ranks = plugin.getConfigManager().getConfig().ranks;

        RankConfig config = ranks.get(effectiveRank);
        if (config != null) {
            return config;
        }

        return ranks.get("default");
    }

    @Deprecated
    public RankConfig getRankConfig(UUID playerUuid, String worldId) {
        return getRankConfig(playerUuid);
    }

    public int getMaxAuctionSlots(String username) {
        RankConfig config = getRankConfig(username);
        return config != null ? config.maxAuctionSlots : 3;
    }

    public int getMaxAuctionSlots(String username, String worldId) {
        return getMaxAuctionSlots(username);
    }

    public int getMaxAuctionSlots(UUID playerUuid) {

        return 3;
    }

    @Deprecated
    public int getMaxAuctionSlots(UUID playerUuid, String worldId) {
        return getMaxAuctionSlots(playerUuid);
    }

    public double getListingFeePercent(String username) {
        RankConfig config = getRankConfig(username);
        return config != null ? config.auctionFeePercentage : 5.0;
    }

    public double getListingFeePercent(String username, String worldId) {
        return getListingFeePercent(username);
    }

    public double getListingFeePercent(UUID playerUuid) {
        return 5.0;
    }

    @Deprecated
    public double getListingFeePercent(UUID playerUuid, String worldId) {
        return getListingFeePercent(playerUuid);
    }

    public String getEffectiveRank(String username) {

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm != null) {
            GlobalPlayerData data = gpdm.getPlayer(username);
            if (data != null && data.getUuid() != null) {
                try {
                    UUID uuid = UUID.fromString(data.getUuid());
                    return getEffectiveRank(uuid);
                } catch (IllegalArgumentException ignored) {

                }
            }
        }

        Map<String, RankConfig> ranks = plugin.getConfigManager().getConfig().ranks;
        RankDataManager rdm = RankDataManager.getInstance();
        String storedRank = rdm != null ? rdm.getRank(username) : "default";
        if (storedRank != null && ranks.containsKey(storedRank)) {
            return storedRank;
        }

        return "default";
    }

    public RankConfig getRankConfig(String username) {
        String effectiveRank = getEffectiveRank(username);
        Map<String, RankConfig> ranks = plugin.getConfigManager().getConfig().ranks;

        RankConfig config = ranks.get(effectiveRank);
        if (config != null) {
            return config;
        }

        return ranks.get("default");
    }
}
