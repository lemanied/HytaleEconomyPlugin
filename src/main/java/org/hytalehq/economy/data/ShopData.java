package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class ShopData {

    private boolean enabled = true;
    private List<ShopCategory> categories = new ArrayList<>();

    public ShopData() {
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<ShopCategory> getCategories() {
        return categories;
    }

    public void setCategories(List<ShopCategory> categories) {
        this.categories = categories;
    }

    public static class ShopCategory {
        private String id;
        private String name;
        private String iconItemId;
        private int sortOrder;
        private List<ShopItem> items = new ArrayList<>();

        public ShopCategory() {
        }

        public ShopCategory(String id, String name, String iconItemId, int sortOrder) {
            this.id = id;
            this.name = name;
            this.iconItemId = iconItemId;
            this.sortOrder = sortOrder;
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

        public String getIconItemId() {
            return iconItemId;
        }

        public void setIconItemId(String iconItemId) {
            this.iconItemId = iconItemId;
        }

        public int getSortOrder() {
            return sortOrder;
        }

        public void setSortOrder(int sortOrder) {
            this.sortOrder = sortOrder;
        }

        public List<ShopItem> getItems() {
            return items;
        }

        public void setItems(List<ShopItem> items) {
            this.items = items;
        }
    }

    public static class ShopItem {
        private String itemId;
        private String displayName;
        private long buyPrice;
        private long sellPrice;
        private int maxStock;
        private int currentStock;
        private long addedAt;
        private String addedByUuid;

        public ShopItem() {
        }

        public ShopItem(String itemId, String displayName, long buyPrice, long sellPrice) {
            this.itemId = itemId;
            this.displayName = displayName;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
            this.maxStock = -1;
            this.currentStock = -1;
            this.addedAt = System.currentTimeMillis();
        }

        public String getItemId() {
            return itemId;
        }

        public void setItemId(String itemId) {
            this.itemId = itemId;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        public long getBuyPrice() {
            return buyPrice;
        }

        public void setBuyPrice(long buyPrice) {
            this.buyPrice = buyPrice;
        }

        public long getSellPrice() {
            return sellPrice;
        }

        public void setSellPrice(long sellPrice) {
            this.sellPrice = sellPrice;
        }

        public int getMaxStock() {
            return maxStock;
        }

        public void setMaxStock(int maxStock) {
            this.maxStock = maxStock;
        }

        public int getCurrentStock() {
            return currentStock;
        }

        public void setCurrentStock(int currentStock) {
            this.currentStock = currentStock;
        }

        public long getAddedAt() {
            return addedAt;
        }

        public void setAddedAt(long addedAt) {
            this.addedAt = addedAt;
        }

        public String getAddedByUuid() {
            return addedByUuid;
        }

        public void setAddedByUuid(String addedByUuid) {
            this.addedByUuid = addedByUuid;
        }
    }
}
