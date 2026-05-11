package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.stream.Collectors;
import org.hytalehq.economy.config.ConfigPaths;

public class StoreRanksManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static StoreRanksManager instance;

    private final File ranksFile;
    private List<StoreRank> storeRanks;

    public StoreRanksManager(EconomyPlugin plugin) {

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_STORE_RANKS);
        this.ranksFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_STORE_RANKS);
        this.storeRanks = new ArrayList<>();
        load();
        instance = this;
        LOGGER.atInfo().log("StoreRanksManager loaded " + storeRanks.size() + " store ranks.");
    }

    public static StoreRanksManager getInstance() {
        return instance;
    }

    public List<StoreRank> getAllRanksSorted() {
        return storeRanks.stream()
                .sorted(Comparator.comparingInt(StoreRank::getTier))
                .collect(Collectors.toList());
    }

    public StoreRank getRankById(String id) {
        return storeRanks.stream()
                .filter(r -> r.getId().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }

    public StoreRank getNextUpgrade(String currentRankId) {
        return storeRanks.stream()
                .sorted(Comparator.comparingInt(StoreRank::getTier))
                .filter(r -> r.getRequiredRank().equalsIgnoreCase(currentRankId))
                .findFirst()
                .orElse(null);
    }

    public int getPlayerTier(String username) {
        String currentRank = RankDataManager.getInstance().getRank(username);
        if ("default".equalsIgnoreCase(currentRank)) {
            return 0;
        }
        StoreRank storeRank = getRankById(currentRank);
        return storeRank != null ? storeRank.getTier() : 0;
    }

    private void load() {
        if (!ranksFile.exists()) {
            saveDefaults();
            return;
        }

        try (Reader reader = new FileReader(ranksFile)) {
            Type listType = new TypeToken<List<StoreRank>>() {}.getType();
            List<StoreRank> loaded = GSON.fromJson(reader, listType);
            if (loaded != null) {
                this.storeRanks = loaded;
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load store ranks: " + e.getMessage());
            saveDefaults();
        }
    }

    private void saveDefaults() {
        this.storeRanks = createDefaults();
        save();
        LOGGER.atInfo().log("Created default storeranks.json.");
    }

    private List<StoreRank> createDefaults() {
        List<StoreRank> defaults = new ArrayList<>();
        defaults.add(new StoreRank("vip", "VIP", "Access to VIP perks and features",
                1, 500, "default", List.of("lp user {player} parent set vip")));
        defaults.add(new StoreRank("mvp", "MVP", "Enhanced privileges and exclusive rewards",
                2, 1500, "vip", List.of("lp user {player} parent set mvp")));
        defaults.add(new StoreRank("elite", "Elite", "Top-tier rank with all premium benefits",
                3, 5000, "mvp", List.of("lp user {player} parent set elite")));
        return defaults;
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded store ranks: " + storeRanks.size() + " ranks.");
    }

    public void save() {
        try (Writer writer = new FileWriter(ranksFile)) {
            GSON.toJson(storeRanks, writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save store ranks: " + e.getMessage());
        }
    }
}
