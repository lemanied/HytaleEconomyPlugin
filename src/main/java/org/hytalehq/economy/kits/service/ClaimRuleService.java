package org.hytalehq.economy.kits.service;

import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.ClaimState;
import org.hytalehq.economy.kits.model.KitConfig;
import org.hytalehq.economy.kits.model.KitDefinition;
import org.hytalehq.economy.kits.persistence.KitClaimStore;

import java.util.logging.Level;

public class ClaimRuleService {

    private final KitsManager plugin;
    private final KitClaimStore claimStore;
    private final KitConfig config;
    private String currentSeasonId = "season_1";

    public ClaimRuleService(KitsManager plugin, KitClaimStore claimStore, KitConfig config) {
        this.plugin = plugin;
        this.claimStore = claimStore;
        this.config = config;
    }

    public ClaimResult canClaim(String playerUuid, String kitId, KitDefinition kit) {
        ClaimState state = claimStore.getClaimState(playerUuid, kitId);

        if (state == null) {
            state = new ClaimState(playerUuid);
        }

        String mode = kit.getClaimMode().toLowerCase();

        return switch (mode) {
            case "one_time" -> checkOneTime(state);
            case "cooldown" -> checkCooldown(state, kit.getCooldownSeconds());
            case "season" -> checkSeason(state);
            default -> {
                plugin.getLogger().at(Level.WARNING).log("Unknown claim mode: " + mode);
                yield new ClaimResult(false, "Invalid claim mode");
            }
        };
    }

    private ClaimResult checkOneTime(ClaimState state) {
        if (state.isClaimed()) {
            return new ClaimResult(false, "Already claimed");
        }
        return new ClaimResult(true, "Available");
    }

    private ClaimResult checkCooldown(ClaimState state, long cooldownSeconds) {
        long now = System.currentTimeMillis() / 1000;
        long lastClaim = state.getLastClaimEpoch();

        if (lastClaim == 0) {
            return new ClaimResult(true, "Available");
        }

        long elapsed = now - lastClaim;

        if (elapsed < cooldownSeconds) {
            long remaining = cooldownSeconds - elapsed;
            long hours = remaining / 3600;
            long minutes = (remaining % 3600) / 60;

            String timeStr = hours > 0
                ? hours + "h " + minutes + "m"
                : minutes + "m";

            return new ClaimResult(false, "Cooldown: " + timeStr);
        }

        return new ClaimResult(true, "Available");
    }

    private ClaimResult checkSeason(ClaimState state) {
        String claimedSeason = state.getClaimedSeasonId();

        if (claimedSeason == null || !claimedSeason.equals(currentSeasonId)) {
            return new ClaimResult(true, "Available");
        }

        return new ClaimResult(false, "Already claimed this season");
    }

    public void recordClaim(String playerUuid, String kitId, KitDefinition kit) {
        ClaimState state = claimStore.getClaimState(playerUuid, kitId);

        if (state == null) {
            state = new ClaimState(playerUuid);
        }

        String mode = kit.getClaimMode().toLowerCase();

        switch (mode) {
            case "one_time":
                state.setClaimed(true);
                break;

            case "cooldown":
                state.setLastClaimEpoch(System.currentTimeMillis() / 1000);
                break;

            case "season":
                state.setClaimedSeasonId(currentSeasonId);
                break;
        }

        claimStore.saveClaimState(playerUuid, kitId, state);
        plugin.getLogger().at(Level.INFO).log("Recorded claim for player: " + playerUuid + ", kit: " + kitId);
    }

    public boolean resetPlayer(String playerUuid) {
        claimStore.resetPlayer(playerUuid);
        plugin.getLogger().at(Level.INFO).log("Reset all kit claims for: " + playerUuid);
        return true;
    }

    public boolean resetPlayerKit(String playerUuid, String kitId) {
        claimStore.resetPlayerKit(playerUuid, kitId);
        plugin.getLogger().at(Level.INFO).log("Reset kit '" + kitId + "' claim for: " + playerUuid);
        return true;
    }

    public void resetAll() {
        claimStore.resetAll();
        plugin.getLogger().at(Level.INFO).log("Reset all claim states");
    }

    public void setCurrentSeason(String seasonId) {
        this.currentSeasonId = seasonId;
        plugin.getLogger().at(Level.INFO).log("Set current season to: " + seasonId);
    }

    public String getCurrentSeason() {
        return currentSeasonId;
    }

    public static class ClaimResult {
        private final boolean allowed;
        private final String reason;

        public ClaimResult(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason;
        }

        public boolean isAllowed() {
            return allowed;
        }

        public String getReason() {
            return reason;
        }
    }
}
