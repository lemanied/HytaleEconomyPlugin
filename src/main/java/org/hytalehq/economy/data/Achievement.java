package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class Achievement {

    private String id;
    private String name;
    private String description;
    private String trigger;
    private String statType;
    private int required;

    private String category;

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

    public Achievement() {
        this.items = new ArrayList<>();
    }

    public Achievement(String id, String name, String description, String trigger, int required) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.trigger = trigger;
        this.required = required;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTrigger() {
        return trigger;
    }

    public void setTrigger(String trigger) {
        this.trigger = trigger;
    }

    public String getStatType() {
        return statType;
    }

    public void setStatType(String statType) {
        this.statType = statType;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getRequired() {
        return required;
    }

    public void setRequired(int required) {
        this.required = required;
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

    public boolean isStatBased() {
        return "stat_threshold".equals(trigger) && statType != null;
    }
}
