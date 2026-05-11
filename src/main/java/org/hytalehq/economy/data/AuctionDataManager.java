package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.service.PermissionManager;
import org.hytalehq.economy.util.DebugLogger;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class AuctionDataManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static AuctionDataManager defaultInstance;

    private final EconomyPlugin plugin;
    private final String worldId;
    private final File auctionsFile;
    private final Map<String, AuctionListing> listings;
    private final Object saveLock = new Object();

    private PlayerDataManager getPlayerDataManager() {
        DebugLogger.log("AuctionDataManager", "getPlayerDataManager() called for world '" + worldId + "'");
        DebugLogger.logThread("AuctionDataManager", "getPlayerDataManager()");
        PlayerDataManager pdm = plugin.getPlayerManager(worldId);
        DebugLogger.log("AuctionDataManager", "getPlayerDataManager() returned: " + pdm);
        return pdm;
    }

    public AuctionDataManager(EconomyPlugin plugin, String worldId) {
        long start = System.nanoTime();
        DebugLogger.logAlways("AuctionDataManager", "CONSTRUCTOR START for world '" + worldId + "'");
        DebugLogger.logThread("AuctionDataManager", "constructor");

        this.plugin = plugin;
        this.worldId = worldId;

        File worldFolder = new File(plugin.getDataFolder(), "worlds/" + worldId);
        if (!worldFolder.exists()) {
            DebugLogger.log("AuctionDataManager", "Creating world folder: " + worldFolder);
            worldFolder.mkdirs();
        }
        this.auctionsFile = new File(worldFolder, "auctions.json");
        this.listings = new ConcurrentHashMap<>();
        DebugLogger.log("AuctionDataManager", "Auctions file: " + auctionsFile);

        DebugLogger.log("AuctionDataManager", "Loading auctions from file...");
        load();
        DebugLogger.logTiming("AuctionDataManager", "CONSTRUCTOR END", start);
        LOGGER.atInfo().log("AuctionDataManager initialized for world '" + worldId + "' with " + listings.size() + " active listings.");
    }

    public AuctionDataManager(EconomyPlugin plugin) {
        this(plugin, "default");
        defaultInstance = this;
    }

    public String getWorldId() {
        return worldId;
    }

    @Deprecated
    public static AuctionDataManager getInstance() {
        return defaultInstance;
    }

    public AuctionListing createListing(String sellerUsername, String sellerName, String itemId,
                                        String itemName, int quantity, long buyNowPrice,
                                        boolean allowBidding, long startingBid,
                                        String category, int durationHours) {

        int currentSlots = getPlayerListingCount(sellerUsername);
        int maxSlots = getMaxAuctionSlots(sellerUsername);

        if (currentSlots >= maxSlots) {
            return null;
        }

        AuctionListing listing = new AuctionListing(
                sellerUsername, sellerName, itemId, itemName, quantity,
                buyNowPrice, allowBidding, startingBid, category, durationHours
        );

        listings.put(listing.getListingId(), listing);
        save();

        LOGGER.atInfo().log("Created listing " + listing.getListingId() + " by " + sellerName);
        return listing;
    }

    public AuctionListing createListing(UUID sellerUuid, String sellerName, String itemId,
                                        String itemName, int quantity, long buyNowPrice,
                                        boolean allowBidding, long startingBid,
                                        String category, int durationHours) {
        return createListing(sellerName, sellerName, itemId, itemName, quantity,
                buyNowPrice, allowBidding, startingBid, category, durationHours);
    }

    public AuctionListing getListing(String listingId) {
        return listings.get(listingId);
    }

    public List<AuctionListing> getActiveListings() {
        return listings.values().stream()
                .filter(AuctionListing::isActive)
                .collect(Collectors.toList());
    }

    public List<AuctionListing> getPlayerListings(String username) {
        return listings.values().stream()
                .filter(l -> l.isSellerMatch(username) && l.isActive())
                .collect(Collectors.toList());
    }

    public List<AuctionListing> getPlayerListings(UUID playerUuid) {
        String uuidStr = playerUuid.toString();
        return listings.values().stream()
                .filter(l -> {
                    String sellerUuid = l.getSellerUuid();
                    return sellerUuid != null && sellerUuid.equals(uuidStr) && l.isActive();
                })
                .collect(Collectors.toList());
    }

    public int getPlayerListingCount(String username) {
        return (int) listings.values().stream()
                .filter(l -> l.isSellerMatch(username) && l.isActive())
                .count();
    }

    public int getPlayerListingCount(UUID playerUuid) {
        String uuidStr = playerUuid.toString();
        return (int) listings.values().stream()
                .filter(l -> {
                    String sellerUuid = l.getSellerUuid();
                    return sellerUuid != null && sellerUuid.equals(uuidStr) && l.isActive();
                })
                .count();
    }

    public int getMaxAuctionSlots(String username) {
        return PermissionManager.getInstance().getMaxAuctionSlots(username, worldId);
    }

    public int getMaxAuctionSlots(UUID playerUuid) {
        return PermissionManager.getInstance().getMaxAuctionSlots(playerUuid, worldId);
    }

    public double getListingFeePercent(String username) {
        return PermissionManager.getInstance().getListingFeePercent(username, worldId);
    }

    public double getListingFeePercent(UUID playerUuid) {
        return PermissionManager.getInstance().getListingFeePercent(playerUuid, worldId);
    }

    public List<AuctionListing> searchListings(String searchTerm, String category,
                                               SortOption sortOption, int page, int pageSize) {
        List<AuctionListing> filtered = listings.values().stream()
                .filter(AuctionListing::isActive)
                .filter(l -> category == null || category.equalsIgnoreCase("ALL") ||
                        l.getCategory().equalsIgnoreCase(category))
                .filter(l -> searchTerm == null || searchTerm.isEmpty() ||
                        l.getItemName().toLowerCase().contains(searchTerm.toLowerCase()))
                .collect(Collectors.toList());

        switch (sortOption) {
            case PRICE_LOW:
                filtered.sort(Comparator.comparingLong(AuctionListing::getEffectivePrice));
                break;
            case PRICE_HIGH:
                filtered.sort((a, b) -> Long.compare(b.getEffectivePrice(), a.getEffectivePrice()));
                break;
            case ENDING_SOON:
                filtered.sort(Comparator.comparingLong(AuctionListing::getExpiresAt));
                break;
            case NEWEST:
                filtered.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                break;
        }

        int start = page * pageSize;
        int end = Math.min(start + pageSize, filtered.size());

        if (start >= filtered.size()) {
            return new ArrayList<>();
        }

        return filtered.subList(start, end);
    }

    public int getListingCount(String searchTerm, String category) {
        return (int) listings.values().stream()
                .filter(AuctionListing::isActive)
                .filter(l -> category == null || category.equalsIgnoreCase("ALL") ||
                        l.getCategory().equalsIgnoreCase(category))
                .filter(l -> searchTerm == null || searchTerm.isEmpty() ||
                        l.getItemName().toLowerCase().contains(searchTerm.toLowerCase()))
                .count();
    }

    public enum SortOption {
        PRICE_LOW, PRICE_HIGH, ENDING_SOON, NEWEST
    }

    public boolean buyNow(String listingId, String buyerUsername, String buyerName) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null || !listing.isActive()) {
            return false;
        }

        if (listing.isSellerMatch(buyerUsername)) {
            return false;
        }

        long price = listing.getBuyNowPrice();
        PlayerDataManager pdm = getPlayerDataManager();

        if (!pdm.hasBalance(buyerUsername, price)) {
            return false;
        }

        synchronized (saveLock) {

            if (!listing.isActive()) {
                return false;
            }

            if (!pdm.removeBalance(buyerUsername, price)) {
                return false;
            }

            double feePercent = getListingFeePercent(listing.getSellerUsername());
            long fee = (long) (price * feePercent / 100.0);
            long sellerReceives = price - fee;

            pdm.addBalance(listing.getSellerUsername(), sellerReceives);

            pdm.addPendingItem(buyerUsername, new PlayerData.PendingItem(
                    listing.getItemId(),
                    listing.getItemName(),
                    listing.getQuantity(),
                    price,
                    listing.getSellerName(),
                    listing.getSellerUuid(),
                    "BUY_NOW"
            ));

            listing.setStatus(AuctionListing.ListingStatus.SOLD);
            save();

            LOGGER.atInfo().log("Listing " + listingId + " purchased by " + buyerName + " for " + price);
            return true;
        }
    }

    public boolean buyNow(String listingId, UUID buyerUuid, String buyerName) {
        return buyNow(listingId, buyerName, buyerName);
    }

    public boolean placeBid(String listingId, String bidderUsername, String bidderName, long bidAmount) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null || !listing.isActive() || !listing.isAllowBidding()) {
            return false;
        }

        if (listing.isSellerMatch(bidderUsername)) {
            return false;
        }

        if (bidAmount < listing.getMinimumBid()) {
            return false;
        }

        PlayerDataManager pdm = getPlayerDataManager();

        if (!pdm.hasBalance(bidderUsername, bidAmount)) {
            return false;
        }

        synchronized (saveLock) {

            if (listing.hasBids()) {
                String previousBidderUsername = listing.getCurrentBidderUsername();
                long previousBid = listing.getCurrentBid();
                if (previousBidderUsername != null) {
                    pdm.addBalance(previousBidderUsername, previousBid);
                    LOGGER.atInfo().log("Refunded " + previousBid + " to previous bidder " + listing.getCurrentBidderName());
                }
            }

            if (!pdm.removeBalance(bidderUsername, bidAmount)) {
                return false;
            }

            if (!listing.placeBid(bidderUsername, bidderName, bidAmount)) {

                pdm.addBalance(bidderUsername, bidAmount);
                return false;
            }

            save();
            LOGGER.atInfo().log("Bid of " + bidAmount + " placed by " + bidderName + " on listing " + listingId);
            return true;
        }
    }

    public boolean placeBid(String listingId, UUID bidderUuid, String bidderName, long bidAmount) {
        return placeBid(listingId, bidderName, bidderName, bidAmount);
    }

    public boolean cancelListing(String listingId, String sellerUsername) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null || !listing.isActive()) {
            return false;
        }

        if (!listing.isSellerMatch(sellerUsername)) {
            return false;
        }

        if (listing.hasBids()) {
            return false;
        }

        synchronized (saveLock) {
            listing.setStatus(AuctionListing.ListingStatus.CANCELLED);

            getPlayerDataManager().addPendingItem(sellerUsername,
                    new PlayerData.PendingItem(
                            listing.getItemId(),
                            listing.getItemName(),
                            listing.getQuantity(),
                            0,
                            "Auction House",
                            "system",
                            "CANCELLED"
                    ));

            save();
            LOGGER.atInfo().log("Listing " + listingId + " cancelled by seller");
            return true;
        }
    }

    public boolean cancelListing(String listingId, UUID sellerUuid) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null) return false;
        return cancelListing(listingId, listing.getSellerUsername());
    }

    public void processExpiredAuctions() {
        List<AuctionListing> expired = listings.values().stream()
                .filter(l -> l.getStatus() == AuctionListing.ListingStatus.ACTIVE && l.isExpired())
                .collect(Collectors.toList());

        for (AuctionListing listing : expired) {
            synchronized (saveLock) {
                if (listing.hasBids()) {

                    listing.setStatus(AuctionListing.ListingStatus.SOLD);

                    long salePrice = listing.getCurrentBid();
                    double feePercent = getListingFeePercent(listing.getSellerUsername());
                    long fee = (long) (salePrice * feePercent / 100.0);
                    long sellerReceives = salePrice - fee;

                    PlayerDataManager pdm = getPlayerDataManager();

                    pdm.addBalance(listing.getSellerUsername(), sellerReceives);

                    String winnerUsername = listing.getCurrentBidderUsername();
                    if (winnerUsername != null) {
                        pdm.addPendingItem(winnerUsername,
                                new PlayerData.PendingItem(
                                        listing.getItemId(),
                                        listing.getItemName(),
                                        listing.getQuantity(),
                                        salePrice,
                                        listing.getSellerName(),
                                        listing.getSellerUuid(),
                                        "AUCTION_WON"
                                ));
                    }

                    LOGGER.atInfo().log("Auction " + listing.getListingId() + " won by " +
                            listing.getCurrentBidderName() + " for " + salePrice);
                } else {

                    listing.setStatus(AuctionListing.ListingStatus.EXPIRED);

                    getPlayerDataManager().addPendingItem(listing.getSellerUsername(),
                            new PlayerData.PendingItem(
                                    listing.getItemId(),
                                    listing.getItemName(),
                                    listing.getQuantity(),
                                    0,
                                    "Auction House",
                                    "system",
                                    "EXPIRED"
                            ));

                    LOGGER.atInfo().log("Auction " + listing.getListingId() + " expired without bids");
                }
            }
        }

        if (!expired.isEmpty()) {
            save();
        }
    }

    private void load() {
        if (!auctionsFile.exists()) {
            return;
        }

        try (Reader reader = new FileReader(auctionsFile)) {
            Type listType = new TypeToken<List<AuctionListing>>() {}.getType();
            List<AuctionListing> loaded = GSON.fromJson(reader, listType);
            if (loaded != null) {
                for (AuctionListing listing : loaded) {
                    listings.put(listing.getListingId(), listing);
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load auctions: " + e.getMessage());
        }

        migrateListingsToUsername();
    }

    private void migrateListingsToUsername() {
        int migratedCount = 0;

        for (AuctionListing listing : listings.values()) {
            boolean needsSave = false;

            if (!listing.hasSellerUsername()) {
                listing.migrateSellerUsername();
                needsSave = true;
            }

            if (listing.hasBids() && !listing.hasCurrentBidderUsername()) {
                listing.migrateCurrentBidderUsername();
                needsSave = true;
            }

            if (listing.migrateBidHistory()) {
                needsSave = true;
            }

            if (needsSave) {
                migratedCount++;
            }
        }

        if (migratedCount > 0) {
            save();
            LOGGER.atInfo().log("Migrated " + migratedCount + " auction listings to username-based storage.");
        }
    }

    public void save() {
        try (Writer writer = new FileWriter(auctionsFile)) {
            GSON.toJson(new ArrayList<>(listings.values()), writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save auctions: " + e.getMessage());
        }
    }

    public void cleanupOldListings() {
        long cutoff = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000);
        int removed = 0;

        Iterator<Map.Entry<String, AuctionListing>> iter = listings.entrySet().iterator();
        while (iter.hasNext()) {
            AuctionListing listing = iter.next().getValue();
            if (listing.getStatus() != AuctionListing.ListingStatus.ACTIVE &&
                    listing.getExpiresAt() < cutoff) {
                iter.remove();
                removed++;
            }
        }

        if (removed > 0) {
            save();
            LOGGER.atInfo().log("Cleaned up " + removed + " old listings.");
        }
    }
}
