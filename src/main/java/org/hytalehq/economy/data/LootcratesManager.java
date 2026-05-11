package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;

import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import org.hytalehq.economy.config.ConfigPaths;

public class LootcratesManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static LootcratesManager instance;

    private final File lootcratesFile;
    private List<LootcrateKey> lootcrateKeys;

    public LootcratesManager(EconomyPlugin plugin) {

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_LOOTCRATES);
        this.lootcratesFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_LOOTCRATES);
        this.lootcrateKeys = new ArrayList<>();
        load();
        instance = this;
        LOGGER.atInfo().log("LootcratesManager loaded " + lootcrateKeys.size() + " lootcrate keys.");
    }

    public static LootcratesManager getInstance() {
        return instance;
    }

    public List<LootcrateKey> getAllKeys() {
        return new ArrayList<>(lootcrateKeys);
    }

    public LootcrateKey getKeyById(String id) {
        return lootcrateKeys.stream()
                .filter(k -> k.getId().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }

    private void load() {
        if (!lootcratesFile.exists()) {
            saveDefaults();
            return;
        }

        try (Reader reader = new FileReader(lootcratesFile)) {
            Type listType = new TypeToken<List<LootcrateKey>>() {}.getType();
            List<LootcrateKey> loaded = GSON.fromJson(reader, listType);
            if (loaded != null) {
                this.lootcrateKeys = loaded;
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load lootcrate keys: " + e.getMessage());
            saveDefaults();
        }
    }

    private void saveDefaults() {
        this.lootcrateKeys = createDefaults();
        save();
        LOGGER.atInfo().log("Created default lootcrates.json.");
    }

    private List<LootcrateKey> createDefaults() {
        List<LootcrateKey> defaults = new ArrayList<>();
        defaults.add(new LootcrateKey("common_key", "Common Key", "Opens a Common Lootcrate",
                100, List.of("crate givekey {player} common {quantity}")));
        defaults.add(new LootcrateKey("rare_key", "Rare Key", "Opens a Rare Lootcrate",
                250, List.of("crate givekey {player} rare {quantity}")));
        defaults.add(new LootcrateKey("legendary_key", "Legendary Key", "Opens a Legendary Lootcrate",
                500, List.of("crate givekey {player} legendary {quantity}")));
        return defaults;
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded lootcrate keys: " + lootcrateKeys.size() + " keys.");
    }

    public void save() {
        try (Writer writer = new FileWriter(lootcratesFile)) {
            GSON.toJson(lootcrateKeys, writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save lootcrate keys: " + e.getMessage());
        }
    }
}
