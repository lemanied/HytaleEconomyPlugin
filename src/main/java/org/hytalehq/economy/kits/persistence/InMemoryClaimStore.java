package org.hytalehq.economy.kits.persistence;

import org.hytalehq.economy.kits.model.ClaimState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryClaimStore implements KitClaimStore {

    private final Map<String, Map<String, ClaimState>> claimStates = new ConcurrentHashMap<>();

    @Override
    public ClaimState getClaimState(String playerUuid, String kitId) {
        Map<String, ClaimState> kitMap = claimStates.get(playerUuid);
        return kitMap != null ? kitMap.get(kitId) : null;
    }

    @Override
    public void saveClaimState(String playerUuid, String kitId, ClaimState state) {
        claimStates.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>())
                   .put(kitId, state);
    }

    @Override
    public void resetPlayer(String playerUuid) {
        claimStates.remove(playerUuid);
    }

    @Override
    public void resetPlayerKit(String playerUuid, String kitId) {
        Map<String, ClaimState> kitMap = claimStates.get(playerUuid);
        if (kitMap != null) {
            kitMap.remove(kitId);
            if (kitMap.isEmpty()) {
                claimStates.remove(playerUuid);
            }
        }
    }

    @Override
    public void resetAll() {
        claimStates.clear();
    }

    @Override
    public void saveAll() {

    }
}
