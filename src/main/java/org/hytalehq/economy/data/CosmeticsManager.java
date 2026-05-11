package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import org.hytalehq.economy.config.ConfigPaths;

public class CosmeticsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static CosmeticsManager instance;

    private final File cosmeticsFile;
    private final Object saveLock = new Object();
    private CosmeticsData cosmeticsData;

    public CosmeticsManager(EconomyPlugin plugin) {

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_COSMETICS);
        this.cosmeticsFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_COSMETICS);
        this.cosmeticsData = new CosmeticsData();
        load();
        instance = this;
        LOGGER.atInfo().log("CosmeticsManager loaded " + cosmeticsData.getItems().size() + " cosmetic items.");
    }

    public static CosmeticsManager getInstance() {
        return instance;
    }

    public List<CosmeticsData.CosmeticItem> getItems() {
        return cosmeticsData.getItems();
    }

    public void trackClick(String itemId) {
        cosmeticsData.incrementClick(itemId);
        save();
    }

    public long getClickCount(String itemId) {
        return cosmeticsData.getClickCount(itemId);
    }

    private void load() {
        if (!cosmeticsFile.exists()) {
            saveDefaults();
            return;
        }

        try (Reader reader = new FileReader(cosmeticsFile)) {
            CosmeticsData loaded = GSON.fromJson(reader, CosmeticsData.class);
            if (loaded != null) {
                this.cosmeticsData = loaded;
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load cosmetics data: " + e.getMessage());
            saveDefaults();
        }
    }

    private void saveDefaults() {
        this.cosmeticsData = createDefaults();
        save();
        LOGGER.atInfo().log("Created default cosmetics.json.");
    }

    private CosmeticsData createDefaults() {
        CosmeticsData data = new CosmeticsData();
        List<CosmeticsData.CosmeticItem> items = new ArrayList<>();
        items.add(new CosmeticsData.CosmeticItem("wings_angel", "Angel Wings", "Cosmetic angel wings"));
        items.add(new CosmeticsData.CosmeticItem("aura_fire", "Fire Aura", "Fiery particle effects"));
        items.add(new CosmeticsData.CosmeticItem("trail_rainbow", "Rainbow Trail", "Colorful movement trail"));
        items.add(new CosmeticsData.CosmeticItem("hat_crown", "Golden Crown", "A majestic golden crown"));
        data.setItems(items);
        return data;
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded cosmetics: " + cosmeticsData.getItems().size() + " items.");
    }

    public void save() {
        synchronized (saveLock) {
            try (Writer writer = new FileWriter(cosmeticsFile)) {
                GSON.toJson(cosmeticsData, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save cosmetics data: " + e.getMessage());
            }
        }
    }
}
