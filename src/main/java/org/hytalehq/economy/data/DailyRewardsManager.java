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

public class DailyRewardsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static DailyRewardsManager instance;

    private final EconomyPlugin plugin;
    private final File rewardsFile;
    private List<DailyReward> rewards;

    public DailyRewardsManager(EconomyPlugin plugin) {
        this.plugin = plugin;

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_DAILY_REWARDS);
        this.rewardsFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_DAILY_REWARDS);
        this.rewards = new ArrayList<>();

        load();
        instance = this;
        LOGGER.atInfo().log("DailyRewardsManager loaded " + rewards.size() + " rewards.");
    }

    public static DailyRewardsManager getInstance() {
        return instance;
    }

    public List<DailyReward> getAllRewards() {
        return new ArrayList<>(rewards);
    }

    public DailyReward getRewardForDay(int day) {

        int effectiveDay = ((day - 1) % 30) + 1;

        return rewards.stream()
            .filter(r -> r.getDay() == effectiveDay)
            .findFirst()
            .orElse(null);
    }

    public List<DailyReward> getRewardsSortedByDay() {
        return rewards.stream()
            .sorted(Comparator.comparingInt(DailyReward::getDay))
            .collect(Collectors.toList());
    }

    public int getMaxDay() {
        return rewards.stream()
            .mapToInt(DailyReward::getDay)
            .max()
            .orElse(30);
    }

    private void load() {
        if (!rewardsFile.exists()) {
            saveDefaultRewards();
            return;
        }

        try (Reader reader = new FileReader(rewardsFile)) {
            Type listType = new TypeToken<List<DailyReward>>() {}.getType();
            List<DailyReward> loaded = GSON.fromJson(reader, listType);
            if (loaded != null) {
                this.rewards = loaded;
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load daily rewards: " + e.getMessage());
            saveDefaultRewards();
        }
    }

    private void saveDefaultRewards() {

        try (InputStream is = plugin.getResource("dailyrewards.json")) {
            if (is != null) {
                try (Reader reader = new InputStreamReader(is)) {
                    Type listType = new TypeToken<List<DailyReward>>() {}.getType();
                    this.rewards = GSON.fromJson(reader, listType);
                    save();
                    LOGGER.atInfo().log("Copied default dailyrewards.json from resources.");
                    return;
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to copy dailyrewards.json from resources: " + e.getMessage());
        }

        this.rewards = createDefaultRewards();
        save();
        LOGGER.atInfo().log("Created default dailyrewards.json.");
    }

    private List<DailyReward> createDefaultRewards() {
        List<DailyReward> defaults = new ArrayList<>();

        for (int day = 1; day <= 30; day++) {
            DailyReward reward = new DailyReward(day, "Day " + day);

            if (day % 7 == 0) {
                int week = day / 7;
                reward.setName("Week " + week + " Bonus!");
                reward.setNormalCurrency(1000L * week);
                reward.setPremiumCurrency(10L * week);
            } else if (day == 30) {

                reward.setName("Monthly Bonus!");
                reward.setNormalCurrency(10000);
                reward.setPremiumCurrency(100);
            } else {

                reward.setNormalCurrency(100L + (day * 50L));
            }

            defaults.add(reward);
        }

        return defaults;
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded daily rewards: " + rewards.size() + " rewards.");
    }

    public void save() {
        try (Writer writer = new FileWriter(rewardsFile)) {
            GSON.toJson(rewards, writer);
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to save daily rewards: " + e.getMessage());
        }
    }
}
