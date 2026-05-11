package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class DailyReward {

    private int day;
    private String name;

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

    public DailyReward() {
        this.items = new ArrayList<>();
    }

    public DailyReward(int day, String name) {
        this.day = day;
        this.name = name;
        this.items = new ArrayList<>();
        this.premiumCurrency = 0;
        this.normalCurrency = 0;
    }

    public int getDay() {
        return day;
    }

    public void setDay(int day) {
        this.day = day;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
}
