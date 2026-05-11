package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CosmeticsData {

    private List<CosmeticItem> items = new ArrayList<>();
    private Map<String, Long> clickCounts = new HashMap<>();

    public CosmeticsData() {}

    public List<CosmeticItem> getItems() { return items; }
    public void setItems(List<CosmeticItem> items) { this.items = items; }

    public Map<String, Long> getClickCounts() { return clickCounts; }
    public void setClickCounts(Map<String, Long> clickCounts) { this.clickCounts = clickCounts; }

    public void incrementClick(String itemId) {
        clickCounts.merge(itemId, 1L, Long::sum);
    }

    public long getClickCount(String itemId) {
        return clickCounts.getOrDefault(itemId, 0L);
    }

    public static class CosmeticItem {
        private String id;
        private String name;
        private String description;

        public CosmeticItem() {}

        public CosmeticItem(String id, String name, String description) {
            this.id = id;
            this.name = name;
            this.description = description;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}
