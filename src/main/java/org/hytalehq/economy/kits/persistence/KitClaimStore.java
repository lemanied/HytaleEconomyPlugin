package org.hytalehq.economy.kits.persistence;

import org.hytalehq.economy.kits.model.ClaimState;

public interface KitClaimStore {

    ClaimState getClaimState(String playerUuid, String kitId);

    void saveClaimState(String playerUuid, String kitId, ClaimState state);

    void resetPlayer(String playerUuid);

    void resetPlayerKit(String playerUuid, String kitId);

    void resetAll();

    void saveAll();
}
