package org.hytalehq.economy.data;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

public class PlayerStats {

    private String username;
    private String schemaVersion = "1.0.0";

    private AtomicLong blocksBroken = new AtomicLong(0);
    private AtomicLong blocksPlaced = new AtomicLong(0);

    private AtomicLong playersKilled = new AtomicLong(0);
    private AtomicLong mobsKilled = new AtomicLong(0);
    private AtomicLong deaths = new AtomicLong(0);

    private AtomicLong itemsCrafted = new AtomicLong(0);

    private AtomicLong distanceTravelled = new AtomicLong(0);

    private Set<String> uniqueEquipmentWorn = new HashSet<>();

    private transient double lastX = Double.NaN;
    private transient double lastY = Double.NaN;
    private transient double lastZ = Double.NaN;

    private long lastUpdated;

    public PlayerStats() {
        initAtomics();
    }

    public PlayerStats(String username) {
        this.username = username.toLowerCase();
        initAtomics();
    }

    private void initAtomics() {
        if (blocksBroken == null) blocksBroken = new AtomicLong(0);
        if (blocksPlaced == null) blocksPlaced = new AtomicLong(0);
        if (playersKilled == null) playersKilled = new AtomicLong(0);
        if (mobsKilled == null) mobsKilled = new AtomicLong(0);
        if (deaths == null) deaths = new AtomicLong(0);
        if (itemsCrafted == null) itemsCrafted = new AtomicLong(0);
        if (distanceTravelled == null) distanceTravelled = new AtomicLong(0);
        if (uniqueEquipmentWorn == null) uniqueEquipmentWorn = new HashSet<>();
    }

    public void postDeserialize() {
        initAtomics();
    }

    public void incrementBlocksBroken() {
        blocksBroken.incrementAndGet();
        updateTimestamp();
    }

    public void incrementBlocksPlaced() {
        blocksPlaced.incrementAndGet();
        updateTimestamp();
    }

    public void incrementPlayersKilled() {
        playersKilled.incrementAndGet();
        updateTimestamp();
    }

    public void incrementMobsKilled() {
        mobsKilled.incrementAndGet();
        updateTimestamp();
    }

    public void incrementDeaths() {
        deaths.incrementAndGet();
        updateTimestamp();
    }

    public void addItemsCrafted(long count) {
        itemsCrafted.addAndGet(count);
        updateTimestamp();
    }

    public void addDistanceTravelled(double distanceBlocks) {

        long centimeters = (long) (distanceBlocks * 100);
        distanceTravelled.addAndGet(centimeters);
        updateTimestamp();
    }

    public boolean trackEquipmentWorn(String itemId) {
        boolean added = uniqueEquipmentWorn.add(itemId);
        if (added) {
            updateTimestamp();
        }
        return added;
    }

    public double updatePosition(double x, double y, double z) {
        if (Double.isNaN(lastX)) {

            lastX = x;
            lastY = y;
            lastZ = z;
            return 0;
        }

        double dx = x - lastX;
        double dy = y - lastY;
        double dz = z - lastZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        lastX = x;
        lastY = y;
        lastZ = z;

        if (distance > 100) {
            return 0;
        }

        if (distance > 0.01) {
            addDistanceTravelled(distance);
        }

        return distance;
    }

    public void resetPositionTracking() {
        lastX = Double.NaN;
        lastY = Double.NaN;
        lastZ = Double.NaN;
    }

    public String getUsername() {
        return username;
    }

    public long getBlocksBroken() {
        return blocksBroken.get();
    }

    public long getBlocksPlaced() {
        return blocksPlaced.get();
    }

    public long getPlayersKilled() {
        return playersKilled.get();
    }

    public long getMobsKilled() {
        return mobsKilled.get();
    }

    public long getDeaths() {
        return deaths.get();
    }

    public long getItemsCrafted() {
        return itemsCrafted.get();
    }

    public long getDistanceTravelled() {
        return distanceTravelled.get() / 100;
    }

    public long getDistanceTravelledRaw() {
        return distanceTravelled.get();
    }

    public int getUniqueEquipmentCount() {
        return uniqueEquipmentWorn.size();
    }

    public Set<String> getUniqueEquipmentWorn() {
        return new HashSet<>(uniqueEquipmentWorn);
    }

    public long getLastUpdated() {
        return lastUpdated;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setLastUpdated(long lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    private void updateTimestamp() {
        this.lastUpdated = System.currentTimeMillis();
    }

    public long getStatValue(StatType type) {
        return switch (type) {
            case BLOCK_BROKEN -> getBlocksBroken();
            case BLOCK_PLACED -> getBlocksPlaced();
            case PLAYER_KILLED -> getPlayersKilled();
            case MOB_KILLED -> getMobsKilled();
            case DEATH -> getDeaths();
            case ITEM_CRAFTED -> getItemsCrafted();
            case DISTANCE_MOVED -> getDistanceTravelled();
            case EQUIPMENT_WORN -> getUniqueEquipmentCount();
        };
    }
}
