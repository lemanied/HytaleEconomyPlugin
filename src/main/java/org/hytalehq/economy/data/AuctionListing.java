package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AuctionListing {

    private String listingId;
    private String sellerUsername;
    private String sellerUuid;
    private String sellerName;
    private String itemId;
    private String itemName;
    private int quantity;
    private long buyNowPrice;
    private boolean allowBidding;
    private long startingBid;
    private long currentBid;
    private String currentBidderUsername;
    private String currentBidderUuid;
    private String currentBidderName;
    private List<BidHistory> bidHistory;
    private String category;
    private long createdAt;
    private long expiresAt;
    private ListingStatus status;

    public static class BidHistory {
        public String bidderUsername;
        public String bidderUuid;
        public String bidderName;
        public long amount;
        public long timestamp;

        public BidHistory() {}

        public BidHistory(String bidderUsername, String bidderName, long amount) {
            this.bidderUsername = bidderUsername.toLowerCase();
            this.bidderUuid = null;
            this.bidderName = bidderName;
            this.amount = amount;
            this.timestamp = System.currentTimeMillis();
        }

        public BidHistory(UUID bidderUuid, String bidderName, long amount) {
            this.bidderUsername = bidderName.toLowerCase();
            this.bidderUuid = bidderUuid != null ? bidderUuid.toString() : null;
            this.bidderName = bidderName;
            this.amount = amount;
            this.timestamp = System.currentTimeMillis();
        }

        public String getBidderUsername() {
            if (bidderUsername != null) return bidderUsername;
            return bidderName != null ? bidderName.toLowerCase() : null;
        }
    }

    public enum ListingStatus {
        ACTIVE,
        SOLD,
        EXPIRED,
        CANCELLED
    }

    public AuctionListing() {
        this.bidHistory = new ArrayList<>();
        this.status = ListingStatus.ACTIVE;
    }

    public AuctionListing(String sellerUsername, String sellerName, String itemId, String itemName,
                         int quantity, long buyNowPrice, boolean allowBidding, long startingBid,
                         String category, int durationHours) {
        this.listingId = UUID.randomUUID().toString();
        this.sellerUsername = sellerUsername.toLowerCase();
        this.sellerUuid = null;
        this.sellerName = sellerName;
        this.itemId = itemId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.buyNowPrice = buyNowPrice;
        this.allowBidding = allowBidding;
        this.startingBid = startingBid;
        this.currentBid = 0;
        this.currentBidderUsername = null;
        this.currentBidderUuid = null;
        this.currentBidderName = null;
        this.bidHistory = new ArrayList<>();
        this.category = category;
        this.createdAt = System.currentTimeMillis();
        this.expiresAt = this.createdAt + (durationHours * 60L * 60 * 1000);
        this.status = ListingStatus.ACTIVE;
    }

    public AuctionListing(UUID sellerUuid, String sellerName, String itemId, String itemName,
                         int quantity, long buyNowPrice, boolean allowBidding, long startingBid,
                         String category, int durationHours) {
        this.listingId = UUID.randomUUID().toString();
        this.sellerUsername = sellerName.toLowerCase();
        this.sellerUuid = sellerUuid != null ? sellerUuid.toString() : null;
        this.sellerName = sellerName;
        this.itemId = itemId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.buyNowPrice = buyNowPrice;
        this.allowBidding = allowBidding;
        this.startingBid = startingBid;
        this.currentBid = 0;
        this.currentBidderUsername = null;
        this.currentBidderUuid = null;
        this.currentBidderName = null;
        this.bidHistory = new ArrayList<>();
        this.category = category;
        this.createdAt = System.currentTimeMillis();
        this.expiresAt = this.createdAt + (durationHours * 60L * 60 * 1000);
        this.status = ListingStatus.ACTIVE;
    }

    public String getListingId() {
        return listingId;
    }

    public String getSellerUsername() {
        if (sellerUsername != null) return sellerUsername;

        return sellerName != null ? sellerName.toLowerCase() : null;
    }

    public String getSellerUuid() {
        return sellerUuid;
    }

    public UUID getSellerUuidAsUUID() {
        return sellerUuid != null ? UUID.fromString(sellerUuid) : null;
    }

    public String getSellerName() {
        return sellerName;
    }

    public boolean isSellerMatch(String username) {
        return getSellerUsername().equalsIgnoreCase(username);
    }

    public String getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getBuyNowPrice() {
        return buyNowPrice;
    }

    public boolean isAllowBidding() {
        return allowBidding;
    }

    public long getStartingBid() {
        return startingBid;
    }

    public long getCurrentBid() {
        return currentBid;
    }

    public String getCurrentBidderUsername() {
        if (currentBidderUsername != null) return currentBidderUsername;

        return currentBidderName != null ? currentBidderName.toLowerCase() : null;
    }

    public String getCurrentBidderUuid() {
        return currentBidderUuid;
    }

    public UUID getCurrentBidderUuidAsUUID() {
        return currentBidderUuid != null ? UUID.fromString(currentBidderUuid) : null;
    }

    public String getCurrentBidderName() {
        return currentBidderName;
    }

    public List<BidHistory> getBidHistory() {
        return bidHistory;
    }

    public String getCategory() {
        return category;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public ListingStatus getStatus() {
        return status;
    }

    public void setStatus(ListingStatus status) {
        this.status = status;
    }

    public void setBuyNowPrice(long buyNowPrice) {
        this.buyNowPrice = buyNowPrice;
    }

    public long getMinimumBid() {
        if (currentBid > 0) {
            return currentBid + 1;
        }
        return startingBid > 0 ? startingBid : 1;
    }

    public long getTimeRemainingMs() {
        return Math.max(0, expiresAt - System.currentTimeMillis());
    }

    public String getTimeRemainingFormatted() {
        long ms = getTimeRemainingMs();
        if (ms <= 0) return "Expired";

        long hours = ms / (60 * 60 * 1000);
        long minutes = (ms % (60 * 60 * 1000)) / (60 * 1000);

        if (hours > 0) {
            return hours + "h " + minutes + "m";
        } else {
            return minutes + "m";
        }
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }

    public boolean isActive() {
        return status == ListingStatus.ACTIVE && !isExpired();
    }

    public boolean placeBid(String bidderUsername, String bidderName, long amount) {
        if (!allowBidding) return false;
        if (!isActive()) return false;
        if (amount < getMinimumBid()) return false;
        if (bidderUsername.equalsIgnoreCase(getSellerUsername())) return false;

        this.currentBid = amount;
        this.currentBidderUsername = bidderUsername.toLowerCase();
        this.currentBidderUuid = null;
        this.currentBidderName = bidderName;
        this.bidHistory.add(new BidHistory(bidderUsername, bidderName, amount));

        return true;
    }

    public boolean placeBid(UUID bidderUuid, String bidderName, long amount) {
        if (!allowBidding) return false;
        if (!isActive()) return false;
        if (amount < getMinimumBid()) return false;
        if (bidderUuid != null && bidderUuid.toString().equals(sellerUuid)) return false;

        this.currentBid = amount;
        this.currentBidderUsername = bidderName.toLowerCase();
        this.currentBidderUuid = bidderUuid != null ? bidderUuid.toString() : null;
        this.currentBidderName = bidderName;
        this.bidHistory.add(new BidHistory(bidderUuid, bidderName, amount));

        return true;
    }

    public long getEffectivePrice() {
        if (allowBidding && currentBid > 0) {
            return currentBid;
        }
        return buyNowPrice;
    }

    public boolean hasBids() {
        return currentBid > 0 && (currentBidderUsername != null || currentBidderUuid != null);
    }

    public boolean hasSellerUsername() {
        return sellerUsername != null && !sellerUsername.isEmpty();
    }

    public boolean hasCurrentBidderUsername() {
        return currentBidderUsername != null && !currentBidderUsername.isEmpty();
    }

    public void migrateSellerUsername() {
        if (sellerUsername == null && sellerName != null) {
            sellerUsername = sellerName.toLowerCase();
        }
    }

    public void migrateCurrentBidderUsername() {
        if (currentBidderUsername == null && currentBidderName != null) {
            currentBidderUsername = currentBidderName.toLowerCase();
        }
    }

    public boolean migrateBidHistory() {
        if (bidHistory == null || bidHistory.isEmpty()) {
            return false;
        }

        boolean migrated = false;
        for (BidHistory bid : bidHistory) {
            if (bid.bidderUsername == null && bid.bidderName != null) {
                bid.bidderUsername = bid.bidderName.toLowerCase();
                migrated = true;
            }
        }
        return migrated;
    }
}
