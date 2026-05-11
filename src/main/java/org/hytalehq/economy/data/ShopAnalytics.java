package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class ShopAnalytics {

    private long totalBuyTransactions;
    private long totalSellTransactions;
    private long totalCoinsSpent;
    private long totalCoinsReceived;
    private List<TransactionLog> recentTransactions = new ArrayList<>();

    public ShopAnalytics() {
    }

    public long getTotalBuyTransactions() {
        return totalBuyTransactions;
    }

    public void setTotalBuyTransactions(long totalBuyTransactions) {
        this.totalBuyTransactions = totalBuyTransactions;
    }

    public long getTotalSellTransactions() {
        return totalSellTransactions;
    }

    public void setTotalSellTransactions(long totalSellTransactions) {
        this.totalSellTransactions = totalSellTransactions;
    }

    public long getTotalCoinsSpent() {
        return totalCoinsSpent;
    }

    public void setTotalCoinsSpent(long totalCoinsSpent) {
        this.totalCoinsSpent = totalCoinsSpent;
    }

    public long getTotalCoinsReceived() {
        return totalCoinsReceived;
    }

    public void setTotalCoinsReceived(long totalCoinsReceived) {
        this.totalCoinsReceived = totalCoinsReceived;
    }

    public List<TransactionLog> getRecentTransactions() {
        return recentTransactions;
    }

    public void setRecentTransactions(List<TransactionLog> recentTransactions) {
        this.recentTransactions = recentTransactions;
    }

    public static class TransactionLog {
        private String playerUuid;
        private String playerName;
        private String itemId;
        private int quantity;
        private long price;
        private TransactionType type;
        private long timestamp;

        public TransactionLog() {
        }

        public TransactionLog(String playerUuid, String playerName, String itemId,
                              int quantity, long price, TransactionType type) {
            this.playerUuid = playerUuid;
            this.playerName = playerName;
            this.itemId = itemId;
            this.quantity = quantity;
            this.price = price;
            this.type = type;
            this.timestamp = System.currentTimeMillis();
        }

        public String getPlayerUuid() {
            return playerUuid;
        }

        public void setPlayerUuid(String playerUuid) {
            this.playerUuid = playerUuid;
        }

        public String getPlayerName() {
            return playerName;
        }

        public void setPlayerName(String playerName) {
            this.playerName = playerName;
        }

        public String getItemId() {
            return itemId;
        }

        public void setItemId(String itemId) {
            this.itemId = itemId;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public long getPrice() {
            return price;
        }

        public void setPrice(long price) {
            this.price = price;
        }

        public TransactionType getType() {
            return type;
        }

        public void setType(TransactionType type) {
            this.type = type;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(long timestamp) {
            this.timestamp = timestamp;
        }
    }

    public enum TransactionType {
        BUY,
        SELL
    }
}
