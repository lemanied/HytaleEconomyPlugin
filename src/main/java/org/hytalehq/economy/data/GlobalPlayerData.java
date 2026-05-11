package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GlobalPlayerData {

    private String schemaVersion = "1.0.0";
    private String username;
    private String uuid;
    private String lastKnownName;

    private long premiumBalance;
    private long totalPremiumEarned;
    private long totalPremiumSpent;

    private long totalPlaytimeMinutes;
    private Long sessionJoinTimestamp;

    private Set<String> claimedRewardIds;

    private long lastDailyClaim;
    private int dailyStreak;

    private List<String> ownedTags;
    private String currentTag;

    private long firstJoin;
    private long lastSeen;

    public GlobalPlayerData() {
        this.claimedRewardIds = new HashSet<>();
        this.ownedTags = new ArrayList<>();
    }

    public GlobalPlayerData(String username, String displayName) {
        this.username = username.toLowerCase();
        this.lastKnownName = displayName;
        this.premiumBalance = 0;
        this.totalPremiumEarned = 0;
        this.totalPremiumSpent = 0;
        this.totalPlaytimeMinutes = 0;
        this.sessionJoinTimestamp = null;
        this.claimedRewardIds = new HashSet<>();
        this.lastDailyClaim = 0;
        this.dailyStreak = 0;
        this.ownedTags = new ArrayList<>();
        this.currentTag = null;
        this.firstJoin = System.currentTimeMillis();
        this.lastSeen = System.currentTimeMillis();
    }

    public boolean addPremiumBalance(long amount) {
        if (amount < 0) return false;
        this.premiumBalance += amount;
        this.totalPremiumEarned += amount;
        this.lastSeen = System.currentTimeMillis();
        return true;
    }

    public boolean removePremiumBalance(long amount) {
        if (amount < 0) return false;
        if (this.premiumBalance < amount) return false;
        this.premiumBalance -= amount;
        this.totalPremiumSpent += amount;
        this.lastSeen = System.currentTimeMillis();
        return true;
    }

    public boolean hasPremiumBalance(long amount) {
        return this.premiumBalance >= amount;
    }

    public boolean setPremiumBalance(long amount) {
        if (amount < 0) return false;
        this.premiumBalance = amount;
        this.lastSeen = System.currentTimeMillis();
        return true;
    }

    public void startSession() {
        this.sessionJoinTimestamp = System.currentTimeMillis();
        this.lastSeen = System.currentTimeMillis();
    }

    public long endSession() {
        if (this.sessionJoinTimestamp == null) {
            return 0;
        }

        long sessionMinutes = getCurrentSessionMinutes();
        this.totalPlaytimeMinutes += sessionMinutes;
        this.sessionJoinTimestamp = null;
        this.lastSeen = System.currentTimeMillis();

        return sessionMinutes;
    }

    public long getCurrentSessionMinutes() {
        if (this.sessionJoinTimestamp == null) {
            return 0;
        }
        long now = System.currentTimeMillis();
        long durationMillis = now - this.sessionJoinTimestamp;
        return durationMillis / 60000;
    }

    public long getTotalPlaytimeWithSession() {
        return this.totalPlaytimeMinutes + getCurrentSessionMinutes();
    }

    public boolean hasActiveSession() {
        return this.sessionJoinTimestamp != null;
    }

    public boolean hasClaimedReward(String rewardId) {
        return this.claimedRewardIds != null && this.claimedRewardIds.contains(rewardId);
    }

    public void claimReward(String rewardId) {
        if (this.claimedRewardIds == null) {
            this.claimedRewardIds = new HashSet<>();
        }
        this.claimedRewardIds.add(rewardId);
        this.lastSeen = System.currentTimeMillis();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username != null ? username.toLowerCase() : null;
    }

    public String getUuid() {
        return uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public String getLastKnownName() {
        return lastKnownName;
    }

    public void setLastKnownName(String lastKnownName) {
        this.lastKnownName = lastKnownName;
    }

    public long getPremiumBalance() {
        return premiumBalance;
    }

    public long getTotalPremiumEarned() {
        return totalPremiumEarned;
    }

    public long getTotalPremiumSpent() {
        return totalPremiumSpent;
    }

    public long getTotalPlaytimeMinutes() {
        return totalPlaytimeMinutes;
    }

    public void setTotalPlaytimeMinutes(long totalPlaytimeMinutes) {
        this.totalPlaytimeMinutes = totalPlaytimeMinutes;
    }

    public Long getSessionJoinTimestamp() {
        return sessionJoinTimestamp;
    }

    public Set<String> getClaimedRewardIds() {
        if (this.claimedRewardIds == null) {
            this.claimedRewardIds = new HashSet<>();
        }
        return claimedRewardIds;
    }

    public long getFirstJoin() {
        return firstJoin;
    }

    public void setFirstJoin(long firstJoin) {
        this.firstJoin = firstJoin;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }

    public boolean hasTag(String tagId) {
        return ownedTags != null && ownedTags.contains(tagId);
    }

    public boolean addTag(String tagId) {
        if (ownedTags == null) ownedTags = new ArrayList<>();
        if (ownedTags.contains(tagId)) return false;
        ownedTags.add(tagId);
        lastSeen = System.currentTimeMillis();
        return true;
    }

    public boolean removeTag(String tagId) {
        if (ownedTags == null) return false;
        boolean removed = ownedTags.remove(tagId);
        if (removed && tagId.equals(currentTag)) {
            currentTag = null;
        }
        lastSeen = System.currentTimeMillis();
        return removed;
    }

    public List<String> getOwnedTags() {
        if (ownedTags == null) ownedTags = new ArrayList<>();
        return ownedTags;
    }

    public String getCurrentTag() {
        return currentTag;
    }

    public void setCurrentTag(String currentTag) {
        this.currentTag = currentTag;
        this.lastSeen = System.currentTimeMillis();
    }

    public long getLastDailyClaim() {
        return lastDailyClaim;
    }

    public void setLastDailyClaim(long lastDailyClaim) {
        this.lastDailyClaim = lastDailyClaim;
        this.lastSeen = System.currentTimeMillis();
    }

    public int getDailyStreak() {
        return dailyStreak;
    }

    public void setDailyStreak(int dailyStreak) {
        this.dailyStreak = dailyStreak;
    }
}
