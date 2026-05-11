package org.hytalehq.economy.config.models;

import java.util.ArrayList;
import java.util.List;

public class AdminShopConfig {
    public boolean enabled = true;
    public boolean trackAnalytics = true;
    public List<ShopCategory> categories = new ArrayList<>();

    public static class ShopCategory {
        public String id;
        public String name;
        public String icon;
        public List<ShopItem> items = new ArrayList<>();

        public ShopCategory() {}

        public ShopCategory(String id, String name, String icon) {
            this.id = id;
            this.name = name;
            this.icon = icon;
        }
    }

    public static class ShopItem {
        public String itemId;
        public String displayName;
        public long buyPrice;
        public long sellPrice;
        public int maxStock;
        public int currentStock;

        public ShopItem() {}

        public ShopItem(String itemId, String displayName, long buyPrice, long sellPrice) {
            this.itemId = itemId;
            this.displayName = displayName;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
            this.maxStock = -1;
            this.currentStock = -1;
        }
    }

    public static AdminShopConfig createDefault() {
        AdminShopConfig config = new AdminShopConfig();

        ShopCategory resources = new ShopCategory("resources", "Resources", "Resource_Stone");
        resources.items.add(new ShopItem("Resource_Stone", "Stone", 5, 2));
        resources.items.add(new ShopItem("Resource_Wood", "Wood", 10, 4));
        resources.items.add(new ShopItem("Resource_Iron", "Iron Ore", 50, 20));
        resources.items.add(new ShopItem("Resource_Gold", "Gold Ore", 100, 40));
        config.categories.add(resources);

        ShopCategory tools = new ShopCategory("tools", "Tools", "Tool_Pickaxe_Iron");
        tools.items.add(new ShopItem("Tool_Pickaxe_Stone", "Stone Pickaxe", 100, 30));
        tools.items.add(new ShopItem("Tool_Pickaxe_Iron", "Iron Pickaxe", 300, 100));
        tools.items.add(new ShopItem("Tool_Axe_Stone", "Stone Axe", 100, 30));
        tools.items.add(new ShopItem("Tool_Axe_Iron", "Iron Axe", 300, 100));
        config.categories.add(tools);

        ShopCategory weapons = new ShopCategory("weapons", "Weapons", "Weapon_Sword_Iron");
        weapons.items.add(new ShopItem("Weapon_Sword_Stone", "Stone Sword", 150, 50));
        weapons.items.add(new ShopItem("Weapon_Sword_Iron", "Iron Sword", 400, 150));
        weapons.items.add(new ShopItem("Weapon_Bow", "Bow", 200, 75));
        config.categories.add(weapons);

        return config;
    }
}
