package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class PlaytimeReward {

    private String id;
    private String name;
    private long requiredMinutes;

    private List<ItemReward> items;
    private long premiumCurrency;
    private long normalCurrency;

    public static class ItemReward {
        public String itemId;
        public int quantity;

        public ItemReward() {}

        public ItemReward(String itemId, int quantity) {
            this.itemId = itemId;
            this.quantity = quantity;
        }
    }

    public PlaytimeReward() {
        this.items = new ArrayList<>();
    }

    public PlaytimeReward(String id, String name, long requiredMinutes) {
        this.id = id;
        this.name = name;
        this.requiredMinutes = requiredMinutes;
        this.items = new ArrayList<>();
        this.premiumCurrency = 0;
        this.normalCurrency = 0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getRequiredMinutes() {
        return requiredMinutes;
    }

    public void setRequiredMinutes(long requiredMinutes) {
        this.requiredMinutes = requiredMinutes;
    }

    public List<ItemReward> getItems() {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        return items;
    }

    public void setItems(List<ItemReward> items) {
        this.items = items;
    }

    public long getPremiumCurrency() {
        return premiumCurrency;
    }

    public void setPremiumCurrency(long premiumCurrency) {
        this.premiumCurrency = premiumCurrency;
    }

    public long getNormalCurrency() {
        return normalCurrency;
    }

    public void setNormalCurrency(long normalCurrency) {
        this.normalCurrency = normalCurrency;
    }

    public boolean hasRewards() {
        return premiumCurrency > 0
            || normalCurrency > 0
            || (items != null && !items.isEmpty());
    }

    public String formatRequiredPlaytime() {
        if (requiredMinutes < 60) {
            return requiredMinutes + "m";
        }
        long hours = requiredMinutes / 60;
        long minutes = requiredMinutes % 60;
        if (minutes == 0) {
            return hours + "h";
        }
        return hours + "h " + minutes + "m";
    }
}
