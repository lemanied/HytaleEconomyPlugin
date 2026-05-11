package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.AdminShopConfig;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;
import org.hytalehq.economy.config.ConfigPaths;

public class ShopDataManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static ShopDataManager instance;

    private final EconomyPlugin plugin;
    private final File shopFile;
    private ShopData shopData;
    private final Object saveLock = new Object();

    private Map<String, Long> sellPriceCache = new HashMap<>();

    public ShopDataManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_SHOP);
        this.shopFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_SHOP);

        load();
        instance = this;
        LOGGER.atInfo().log("ShopDataManager initialized with " + getTotalItemCount() + " items in " + shopData.getCategories().size() + " categories.");
    }

    public static ShopDataManager getInstance() {
        return instance;
    }

    public boolean isEnabled() {
        return shopData.isEnabled();
    }

    public void setEnabled(boolean enabled) {
        shopData.setEnabled(enabled);
        save();
    }

    public List<ShopData.ShopCategory> getCategories() {
        return shopData.getCategories().stream()
                .sorted(Comparator.comparingInt(ShopData.ShopCategory::getSortOrder))
                .collect(Collectors.toList());
    }

    public ShopData.ShopCategory getCategory(String categoryId) {
        return shopData.getCategories().stream()
                .filter(c -> c.getId().equals(categoryId))
                .findFirst()
                .orElse(null);
    }

    public ShopData.ShopCategory createCategory(String id, String name, String iconItemId) {

        if (getCategory(id) != null) {
            return null;
        }

        int maxOrder = shopData.getCategories().stream()
                .mapToInt(ShopData.ShopCategory::getSortOrder)
                .max()
                .orElse(-1);

        ShopData.ShopCategory category = new ShopData.ShopCategory(id, name, iconItemId, maxOrder + 1);
        shopData.getCategories().add(category);
        save();

        LOGGER.atInfo().log("Created category: " + name + " (" + id + ")");
        return category;
    }

    public boolean updateCategory(String categoryId, String name, String iconItemId) {
        ShopData.ShopCategory category = getCategory(categoryId);
        if (category == null) {
            return false;
        }

        category.setName(name);
        category.setIconItemId(iconItemId);
        save();

        LOGGER.atInfo().log("Updated category: " + name + " (" + categoryId + ")");
        return true;
    }

    public boolean deleteCategory(String categoryId) {
        ShopData.ShopCategory category = getCategory(categoryId);
        if (category == null) {
            return false;
        }

        if (!category.getItems().isEmpty()) {
            return false;
        }

        shopData.getCategories().remove(category);
        save();

        LOGGER.atInfo().log("Deleted category: " + categoryId);
        return true;
    }

    public boolean moveCategoryUp(String categoryId) {
        List<ShopData.ShopCategory> categories = getCategories();
        for (int i = 1; i < categories.size(); i++) {
            if (categories.get(i).getId().equals(categoryId)) {

                ShopData.ShopCategory current = categories.get(i);
                ShopData.ShopCategory above = categories.get(i - 1);
                int tempOrder = current.getSortOrder();
                current.setSortOrder(above.getSortOrder());
                above.setSortOrder(tempOrder);
                save();
                return true;
            }
        }
        return false;
    }

    public boolean moveCategoryDown(String categoryId) {
        List<ShopData.ShopCategory> categories = getCategories();
        for (int i = 0; i < categories.size() - 1; i++) {
            if (categories.get(i).getId().equals(categoryId)) {

                ShopData.ShopCategory current = categories.get(i);
                ShopData.ShopCategory below = categories.get(i + 1);
                int tempOrder = current.getSortOrder();
                current.setSortOrder(below.getSortOrder());
                below.setSortOrder(tempOrder);
                save();
                return true;
            }
        }
        return false;
    }

    public ShopData.ShopItem addItem(String categoryId, String itemId, String displayName,
                                      long buyPrice, long sellPrice, String addedByUuid) {
        ShopData.ShopCategory category = getCategory(categoryId);
        if (category == null) {
            return null;
        }

        if (findItemById(itemId) != null) {
            return null;
        }

        ShopData.ShopItem item = new ShopData.ShopItem(itemId, displayName, buyPrice, sellPrice);
        item.setAddedByUuid(addedByUuid);
        category.getItems().add(item);

        if (sellPrice > 0) {
            sellPriceCache.put(itemId, sellPrice);
        }

        save();
        LOGGER.atInfo().log("Added item " + displayName + " (" + itemId + ") to category " + categoryId);
        return item;
    }

    public boolean updateItem(String itemId, String displayName, long buyPrice, long sellPrice) {
        ShopData.ShopItem item = findItemById(itemId);
        if (item == null) {
            return false;
        }

        item.setDisplayName(displayName);
        item.setBuyPrice(buyPrice);
        item.setSellPrice(sellPrice);

        if (sellPrice > 0) {
            sellPriceCache.put(itemId, sellPrice);
        } else {
            sellPriceCache.remove(itemId);
        }

        save();
        return true;
    }

    public boolean removeItem(String itemId) {
        for (ShopData.ShopCategory category : shopData.getCategories()) {
            Iterator<ShopData.ShopItem> iter = category.getItems().iterator();
            while (iter.hasNext()) {
                ShopData.ShopItem item = iter.next();
                if (item.getItemId().equals(itemId)) {
                    iter.remove();
                    sellPriceCache.remove(itemId);
                    save();
                    LOGGER.atInfo().log("Removed item: " + itemId);
                    return true;
                }
            }
        }
        return false;
    }

    public ShopData.ShopItem findItemById(String itemId) {
        for (ShopData.ShopCategory category : shopData.getCategories()) {
            for (ShopData.ShopItem item : category.getItems()) {
                if (item.getItemId().equals(itemId)) {
                    return item;
                }
            }
        }
        return null;
    }

    public long getSellPrice(String itemId) {
        return sellPriceCache.getOrDefault(itemId, 0L);
    }

    public Map<String, Long> getSellableItems() {
        return new HashMap<>(sellPriceCache);
    }

    public int getTotalItemCount() {
        return shopData.getCategories().stream()
                .mapToInt(c -> c.getItems().size())
                .sum();
    }

    private void load() {
        if (!shopFile.exists()) {

            if (migrateFromConfig()) {
                LOGGER.atInfo().log("Migrated shop data from config.json to shop.json");
            } else {

                shopData = createDefaultShopData();
                save();
                LOGGER.atInfo().log("Created default shop.json");
            }
        } else {
            try (Reader reader = new FileReader(shopFile)) {
                shopData = GSON.fromJson(reader, ShopData.class);
                if (shopData == null) {
                    shopData = createDefaultShopData();
                }
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to load shop.json: " + e.getMessage());
                shopData = createDefaultShopData();
            }
        }

        rebuildSellPriceCache();
    }

    private boolean migrateFromConfig() {
        try {
            AdminShopConfig oldConfig = plugin.getConfigManager().getConfig().adminShop;
            if (oldConfig == null || oldConfig.categories == null || oldConfig.categories.isEmpty()) {
                return false;
            }

            shopData = new ShopData();
            shopData.setEnabled(oldConfig.enabled);

            int sortOrder = 0;
            for (AdminShopConfig.ShopCategory oldCategory : oldConfig.categories) {
                ShopData.ShopCategory newCategory = new ShopData.ShopCategory(
                        oldCategory.id,
                        oldCategory.name,
                        oldCategory.icon,
                        sortOrder++
                );

                if (oldCategory.items != null) {
                    for (AdminShopConfig.ShopItem oldItem : oldCategory.items) {
                        ShopData.ShopItem newItem = new ShopData.ShopItem(
                                oldItem.itemId,
                                oldItem.displayName,
                                oldItem.buyPrice,
                                oldItem.sellPrice
                        );
                        newItem.setMaxStock(oldItem.maxStock);
                        newItem.setCurrentStock(oldItem.currentStock);
                        newItem.setAddedAt(System.currentTimeMillis());
                        newItem.setAddedByUuid("migrated");
                        newCategory.getItems().add(newItem);
                    }
                }

                shopData.getCategories().add(newCategory);
            }

            save();
            return true;
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to migrate from config.json: " + e.getMessage());
            return false;
        }
    }

    private ShopData createDefaultShopData() {
        ShopData data = new ShopData();

        ShopData.ShopCategory farming = new ShopData.ShopCategory("farming", "Farming", "Plant_Crop_Wheat_Item", 0);
        farming.getItems().add(new ShopData.ShopItem("Plant_Crop_Wheat_Item", "Wheat", 50, 10));
        farming.getItems().add(new ShopData.ShopItem("Plant_Crop_Cotton_Item", "Cotton", 60, 12));
        farming.getItems().add(new ShopData.ShopItem("Ingredient_Fibre", "Plant Fiber", 30, 6));
        farming.getItems().add(new ShopData.ShopItem("Ingredient_Stick", "Stick", 20, 4));
        farming.getItems().add(new ShopData.ShopItem("Ingredient_Tree_Sap", "Tree Sap", 40, 8));
        farming.getItems().add(new ShopData.ShopItem("Ingredient_Tree_Bark", "Tree Bark", 35, 7));
        farming.getItems().add(new ShopData.ShopItem("Ingredient_Life_Essence", "Essence of Life", 500, 100));
        data.getCategories().add(farming);

        ShopData.ShopCategory resources = new ShopData.ShopCategory("resources", "Resources", "Ore_Iron", 1);
        resources.getItems().add(new ShopData.ShopItem("Ore_Copper", "Copper Ore", 50, 10));
        resources.getItems().add(new ShopData.ShopItem("Ore_Iron", "Iron Ore", 100, 20));
        resources.getItems().add(new ShopData.ShopItem("Ore_Gold", "Gold Ore", 200, 40));
        resources.getItems().add(new ShopData.ShopItem("Ore_Silver", "Silver Ore", 150, 30));
        resources.getItems().add(new ShopData.ShopItem("Ingredient_Bar_Copper", "Copper Ingot", 100, 20));
        resources.getItems().add(new ShopData.ShopItem("Ingredient_Bar_Iron", "Iron Ingot", 200, 40));
        resources.getItems().add(new ShopData.ShopItem("Ingredient_Bar_Gold", "Gold Ingot", 400, 80));
        resources.getItems().add(new ShopData.ShopItem("Ingredient_Bar_Silver", "Silver Ingot", 300, 60));
        resources.getItems().add(new ShopData.ShopItem("Ingredient_Bar_Bronze", "Bronze Ingot", 150, 30));
        resources.getItems().add(new ShopData.ShopItem("Ingredient_Bone_Fragment", "Bone Fragment", 80, 16));
        data.getCategories().add(resources);

        ShopData.ShopCategory tools = new ShopData.ShopCategory("tools", "Tools", "Tool_Pickaxe_Crude", 2);
        tools.getItems().add(new ShopData.ShopItem("Tool_Pickaxe_Crude", "Crude Pickaxe", 150, 30));
        tools.getItems().add(new ShopData.ShopItem("Tool_Hatchet_Iron", "Iron Hatchet", 400, 80));
        tools.getItems().add(new ShopData.ShopItem("Tool_Shovel_Iron", "Iron Shovel", 350, 70));
        tools.getItems().add(new ShopData.ShopItem("Tool_Hoe_Crude", "Crude Hoe", 120, 24));
        tools.getItems().add(new ShopData.ShopItem("Tool_Pickaxe_Cobalt", "Cobalt Pickaxe", 1500, 300));
        tools.getItems().add(new ShopData.ShopItem("Tool_Hatchet_Cobalt", "Cobalt Hatchet", 1500, 300));
        tools.getItems().add(new ShopData.ShopItem("Tool_Shovel_Cobalt", "Cobalt Shovel", 1400, 280));
        data.getCategories().add(tools);

        ShopData.ShopCategory weapons = new ShopData.ShopCategory("weapons", "Weapons", "Weapon_Longsword_Iron", 3);
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Longsword_Iron", "Iron Longsword", 500, 100));
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Spear_Iron", "Iron Spear", 450, 90));
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Axe_Iron", "Iron Axe", 480, 96));
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Shield_Iron", "Iron Shield", 400, 80));
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Shortbow_Combat", "Combat Shortbow", 600, 120));
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Arrow_Iron", "Iron Arrow", 20, 4));
        weapons.getItems().add(new ShopData.ShopItem("Weapon_Staff_Iron", "Iron Staff", 550, 110));
        data.getCategories().add(weapons);

        ShopData.ShopCategory armor = new ShopData.ShopCategory("armor", "Armor", "Armor_Iron_Chest", 4);
        armor.getItems().add(new ShopData.ShopItem("Armor_Iron_Head", "Iron Helmet", 300, 60));
        armor.getItems().add(new ShopData.ShopItem("Armor_Iron_Chest", "Iron Chestplate", 500, 100));
        armor.getItems().add(new ShopData.ShopItem("Armor_Iron_Hands", "Iron Gauntlets", 200, 40));
        armor.getItems().add(new ShopData.ShopItem("Armor_Iron_Legs", "Iron Leggings", 400, 80));
        armor.getItems().add(new ShopData.ShopItem("Armor_Leather_Light_Head", "Light Leather Hood", 150, 30));
        armor.getItems().add(new ShopData.ShopItem("Armor_Leather_Light_Chest", "Light Leather Tunic", 250, 50));
        armor.getItems().add(new ShopData.ShopItem("Armor_Cloth_Cotton_Chest", "Cotton Robe", 100, 20));
        data.getCategories().add(armor);

        return data;
    }

    private void rebuildSellPriceCache() {
        sellPriceCache.clear();
        for (ShopData.ShopCategory category : shopData.getCategories()) {
            for (ShopData.ShopItem item : category.getItems()) {
                if (item.getSellPrice() > 0) {
                    sellPriceCache.put(item.getItemId(), item.getSellPrice());
                }
            }
        }
    }

    public void save() {
        synchronized (saveLock) {
            try (Writer writer = new FileWriter(shopFile)) {
                GSON.toJson(shopData, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save shop.json: " + e.getMessage());
            }
        }
    }

    public void reload() {
        synchronized (saveLock) {
            load();
            LOGGER.atInfo().log("Reloaded shop.json: " + getTotalItemCount() + " items in " + shopData.getCategories().size() + " categories.");
        }
    }
}
