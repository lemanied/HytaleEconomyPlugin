package org.hytalehq.economy.kits.model;

public class ClaimState {

    private String playerUuid;
    private boolean claimed;
    private long lastClaimEpoch;
    private String claimedSeasonId;

    public ClaimState() {}

    public ClaimState(String playerUuid) {
        this.playerUuid = playerUuid;
        this.claimed = false;
        this.lastClaimEpoch = 0;
        this.claimedSeasonId = null;
    }

    public String getPlayerUuid() {
        return playerUuid;
    }

    public void setPlayerUuid(String playerUuid) {
        this.playerUuid = playerUuid;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public void setClaimed(boolean claimed) {
        this.claimed = claimed;
    }

    public long getLastClaimEpoch() {
        return lastClaimEpoch;
    }

    public void setLastClaimEpoch(long lastClaimEpoch) {
        this.lastClaimEpoch = lastClaimEpoch;
    }

    public String getClaimedSeasonId() {
        return claimedSeasonId;
    }

    public void setClaimedSeasonId(String claimedSeasonId) {
        this.claimedSeasonId = claimedSeasonId;
    }
}
