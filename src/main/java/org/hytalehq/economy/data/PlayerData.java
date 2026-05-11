package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerData {

    private String username;
    private String uuid;
    private String lastKnownName;
    private long balance;
    private String rank;
    private long lastSeen;
    private long totalEarned;
    private long totalSpent;
    private List<PendingItem> pendingItems;

    public static class PendingItem {
        public String itemId;
        public String itemName;
        public int quantity;
        public long pricePaid;
        public String sellerName;
        public String sellerUuid;
        public String purchaseType;
        public long purchaseTime;
        public long expiresAt;

        public PendingItem() {}

        public PendingItem(String itemId, String itemName, int quantity, long pricePaid,
                          String sellerName, String sellerUuid, String purchaseType) {
            this.itemId = itemId;
            this.itemName = itemName;
            this.quantity = quantity;
            this.pricePaid = pricePaid;
            this.sellerName = sellerName;
            this.sellerUuid = sellerUuid;
            this.purchaseType = purchaseType;
            this.purchaseTime = System.currentTimeMillis();

            this.expiresAt = this.purchaseTime + (7L * 24 * 60 * 60 * 1000);
        }

        public String getSellerUsername() {

            return sellerName != null ? sellerName.toLowerCase() : null;
        }
    }

    public PlayerData() {
        this.pendingItems = new ArrayList<>();
    }

    public PlayerData(String username, String displayName) {
        this.username = username.toLowerCase();
        this.uuid = null;
        this.lastKnownName = displayName;
        this.balance = 0;
        this.rank = "default";
        this.lastSeen = System.currentTimeMillis();
        this.totalEarned = 0;
        this.totalSpent = 0;
        this.pendingItems = new ArrayList<>();
    }

    public PlayerData(UUID uuid, String playerName) {
        this.username = playerName.toLowerCase();
        this.uuid = uuid.toString();
        this.lastKnownName = playerName;
        this.balance = 0;
        this.rank = "default";
        this.lastSeen = System.currentTimeMillis();
        this.totalEarned = 0;
        this.totalSpent = 0;
        this.pendingItems = new ArrayList<>();
    }

    public String getUsername() {
        if (username != null) {
            return username;
        }

        return lastKnownName != null ? lastKnownName.toLowerCase() : null;
    }

    public void setUsername(String username) {
        this.username = username != null ? username.toLowerCase() : null;
    }

    public String getUuid() {
        return uuid;
    }

    public UUID getUuidAsUUID() {
        return uuid != null ? UUID.fromString(uuid) : null;
    }

    public boolean hasUuid() {
        return uuid != null && !uuid.isEmpty();
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid != null ? uuid.toString() : null;
    }

    public String getLastKnownName() {
        return lastKnownName;
    }

    public void setLastKnownName(String name) {
        this.lastKnownName = name;

        if (this.username == null && name != null) {
            this.username = name.toLowerCase();
        }
    }

    public long getBalance() {
        return balance;
    }

    public void setBalance(long balance) {
        this.balance = Math.max(0, balance);
    }

    public String getRank() {
        return rank;
    }

    public void setRank(String rank) {
        this.rank = rank;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void updateLastSeen() {
        this.lastSeen = System.currentTimeMillis();
    }

    public long getTotalEarned() {
        return totalEarned;
    }

    public long getTotalSpent() {
        return totalSpent;
    }

    public List<PendingItem> getPendingItems() {
        return pendingItems;
    }

    public boolean addBalance(long amount) {
        if (amount <= 0) return false;
        this.balance += amount;
        this.totalEarned += amount;
        return true;
    }

    public boolean removeBalance(long amount) {
        if (amount <= 0) return false;
        if (this.balance < amount) return false;
        this.balance -= amount;
        this.totalSpent += amount;
        return true;
    }

    public boolean hasBalance(long amount) {
        return this.balance >= amount;
    }

    public void addPendingItem(PendingItem item) {
        if (this.pendingItems == null) {
            this.pendingItems = new ArrayList<>();
        }
        this.pendingItems.add(item);
    }

    public List<PendingItem> removeExpiredItems() {
        List<PendingItem> expired = new ArrayList<>();
        long now = System.currentTimeMillis();
        pendingItems.removeIf(item -> {
            if (item.expiresAt < now) {
                expired.add(item);
                return true;
            }
            return false;
        });
        return expired;
    }
}
