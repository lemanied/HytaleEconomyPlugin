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

public class PlaytimeRewardsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static PlaytimeRewardsManager instance;

    private final EconomyPlugin plugin;
    private final File rewardsFile;
    private List<PlaytimeReward> rewards;

    public PlaytimeRewardsManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_PLAYTIME_REWARDS);
        this.rewardsFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_PLAYTIME_REWARDS);
        this.rewards = new ArrayList<>();

        load();
        instance = this;
        LOGGER.atInfo().log("PlaytimeRewardsManager loaded " + rewards.size() + " rewards.");
    }

    public static PlaytimeRewardsManager getInstance() {
        return instance;
    }

    public List<PlaytimeReward> getAllRewards() {
        return new ArrayList<>(rewards);
    }

    public PlaytimeReward getReward(String rewardId) {
        return rewards.stream()
            .filter(r -> r.getId().equals(rewardId))
            .findFirst()
            .orElse(null);
    }

    public List<PlaytimeReward> getRewardsSortedByRequirement() {
        return rewards.stream()
            .sorted(Comparator.comparingLong(PlaytimeReward::getRequiredMinutes))
            .collect(Collectors.toList());
    }

    public List<PlaytimeReward> getUnclaimedRewards(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) return Collections.emptyList();

        long totalPlaytime = gpdm.getTotalPlaytime(username);

        return rewards.stream()
            .filter(r -> totalPlaytime >= r.getRequiredMinutes())
            .filter(r -> !gpdm.hasClaimedReward(username, r.getId()))
            .sorted(Comparator.comparingLong(PlaytimeReward::getRequiredMinutes))
            .collect(Collectors.toList());
    }

    public PlaytimeReward getNextReward(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) return null;

        long totalPlaytime = gpdm.getTotalPlaytime(username);

        Optional<PlaytimeReward> unclaimed = rewards.stream()
            .filter(r -> totalPlaytime >= r.getRequiredMinutes())
            .filter(r -> !gpdm.hasClaimedReward(username, r.getId()))
            .min(Comparator.comparingLong(PlaytimeReward::getRequiredMinutes));

        if (unclaimed.isPresent()) {
            return unclaimed.get();
        }

        return rewards.stream()
            .filter(r -> r.getRequiredMinutes() > totalPlaytime)
            .min(Comparator.comparingLong(PlaytimeReward::getRequiredMinutes))
            .orElse(null);
    }

    public boolean hasUnclaimedRewards(String username) {
        return !getUnclaimedRewards(username).isEmpty();
    }

    private void load() {
        if (!rewardsFile.exists()) {
            saveDefaultRewards();
            return;
        }

        try (Reader reader = new FileReader(rewardsFile)) {
            Type listType = new TypeToken<List<PlaytimeReward>>() {}.getType();
            List<PlaytimeReward> loaded = GSON.fromJson(reader, listType);
            if (loaded != null) {
                this.rewards = loaded;
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load playtime rewards: " + e.getMessage());
            saveDefaultRewards();
        }
    }

    private void saveDefaultRewards() {

        try (InputStream is = plugin.getResource("playtimerewards.json")) {
            if (is != null) {
                try (Reader reader = new InputStreamReader(is)) {
                    Type listType = new TypeToken<List<PlaytimeReward>>() {}.getType();
                    this.rewards = GSON.fromJson(reader, listType);
                    save();
                    LOGGER.atInfo().log("Copied default playtimerewards.json from resources.");
                    return;
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to copy playtimerewards.json from resources: " + e.getMessage());
        }

        this.rewards = createDefaultRewards();
        save();
        LOGGER.atInfo().log("Created default playtimerewards.json.");
    }

    private List<PlaytimeReward> createDefaultRewards() {
        List<PlaytimeReward> defaults = new ArrayList<>();

        PlaytimeReward r1 = new PlaytimeReward("playtime_1h", "First Hour", 60);
        r1.setPremiumCurrency(10);
        r1.setNormalCurrency(500);
        defaults.add(r1);

        PlaytimeReward r2 = new PlaytimeReward("playtime_5h", "Dedicated Player", 300);
        r2.setPremiumCurrency(25);
        r2.setNormalCurrency(1000);
        r2.setItems(List.of(new PlaytimeReward.ItemReward("hytale:iron_ingot", 10)));
        defaults.add(r2);

        PlaytimeReward r3 = new PlaytimeReward("playtime_24h", "Full Day", 1440);
        r3.setPremiumCurrency(100);
        r3.setNormalCurrency(5000);
        r3.setItems(List.of(new PlaytimeReward.ItemReward("hytale:diamond", 5)));
        defaults.add(r3);

        PlaytimeReward r4 = new PlaytimeReward("playtime_100h", "Veteran", 6000);
        r4.setPremiumCurrency(500);
        r4.setNormalCurrency(25000);
        r4.setItems(List.of(new PlaytimeReward.ItemReward("hytale:emerald", 10)));
        defaults.add(r4);

        return defaults;
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded playtime rewards: " + rewards.size() + " rewards.");
    }

    public void save() {
        try (Writer writer = new FileWriter(rewardsFile)) {
            GSON.toJson(rewards, writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save playtime rewards: " + e.getMessage());
        }
    }
}
