package org.hytalehq.economy;

import java.io.File;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.annotation.Nonnull;

import org.hytalehq.economy.commands.AuctionHouseCommand;
import org.hytalehq.economy.commands.BalanceCommand;
import org.hytalehq.economy.commands.BalanceTopCommand;
import org.hytalehq.economy.commands.EcoCommand;
import org.hytalehq.economy.commands.GemsCommand;
import org.hytalehq.economy.commands.NametagsCommand;
import org.hytalehq.economy.commands.PayCommand;
import org.hytalehq.economy.commands.PlaytimeCommand;
import org.hytalehq.economy.commands.RewardsCommand;
import org.hytalehq.economy.commands.SellAllCommand;
import org.hytalehq.economy.commands.ShopCommand;
import org.hytalehq.economy.commands.StoreCommand;
import org.hytalehq.economy.config.ConfigManager;
import org.hytalehq.economy.config.models.PremiumCurrencyConfig;
import org.hytalehq.economy.data.AchievementsManager;
import org.hytalehq.economy.data.AuctionDataManager;
import org.hytalehq.economy.data.CosmeticsManager;
import org.hytalehq.economy.data.DailyRewardsManager;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.LootcratesManager;
import org.hytalehq.economy.data.NametagManager;
import org.hytalehq.economy.data.PlayerData;
import org.hytalehq.economy.data.PlayerDataManager;
import org.hytalehq.economy.data.PlaytimeRewardsManager;
import org.hytalehq.economy.data.RankDataManager;
import org.hytalehq.economy.data.ShopDataManager;
import org.hytalehq.economy.data.StatsManager;
import org.hytalehq.economy.data.StoreRanksManager;
import org.hytalehq.economy.events.AchievementEventListener;
import org.hytalehq.economy.events.EcsStatisticsListener;
import org.hytalehq.economy.events.PlayerSessionListener;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.migration.FileStructureMigration;
import org.hytalehq.economy.migration.SchemaMigrationService;
import org.hytalehq.economy.service.AchievementService;
import org.hytalehq.economy.service.DailyRewardService;
import org.hytalehq.economy.service.MigrationService;
import org.hytalehq.economy.service.PermissionManager;
import org.hytalehq.economy.integration.SkillsIntegration;
import org.hytalehq.economy.automessenger.AutoMessengerManager;

import org.hytalehq.economy.util.DebugLogger;
import org.hytalehq.economy.util.WorldUtils;

import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class EconomyPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static EconomyPlugin instance;

    private ConfigManager configManager;

    private PlayerDataManager playerDataManager;
    private AuctionDataManager auctionDataManager;

    private final Map<String, PlayerDataManager> playerManagers = new ConcurrentHashMap<>();
    private final Map<String, AuctionDataManager> auctionManagers = new ConcurrentHashMap<>();

    private ShopDataManager shopDataManager;
    private RankDataManager rankDataManager;
    private PermissionManager permissionManager;
    private ScheduledExecutorService scheduler;

    private GlobalPlayerDataManager globalPlayerDataManager;
    private PlaytimeRewardsManager playtimeRewardsManager;
    private PlayerSessionListener playerSessionListener;

    private DailyRewardsManager dailyRewardsManager;
    private AchievementsManager achievementsManager;
    private DailyRewardService dailyRewardService;
    private AchievementService achievementService;
    private AchievementEventListener achievementEventListener;

    private StatsManager statsManager;
    private EcsStatisticsListener ecsStatisticsListener;

    private StoreRanksManager storeRanksManager;
    private LootcratesManager lootcratesManager;
    private CosmeticsManager cosmeticsManager;

    private NametagManager nametagManager;

    private KitsManager kitsManager;

    private AutoMessengerManager autoMessengerManager;

    private final JavaPluginInit init;

    public EconomyPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        this.init = init;
        instance = this;
        LOGGER.atInfo().log("Hello from " + this.getName() + " version " + this.getManifest().getVersion().toString());
    }

    @Override
    protected void setup() {
        LOGGER.atInfo().log("Setting up plugin " + this.getName());

        new FileStructureMigration(this).runIfNeeded();

        this.configManager = new ConfigManager(this);
        this.configManager.load();

        new SchemaMigrationService(this).runGlobalMigrations();

        this.playerDataManager = new PlayerDataManager(this);
        this.auctionDataManager = new AuctionDataManager(this);
        this.shopDataManager = new ShopDataManager(this);
        this.rankDataManager = new RankDataManager(this);

        this.globalPlayerDataManager = new GlobalPlayerDataManager(this);
        this.playtimeRewardsManager = new PlaytimeRewardsManager(this);

        this.nametagManager = new NametagManager(this);

        this.storeRanksManager = new StoreRanksManager(this);
        this.lootcratesManager = new LootcratesManager(this);
        this.cosmeticsManager = new CosmeticsManager(this);

        this.dailyRewardsManager = new DailyRewardsManager(this);
        this.achievementsManager = new AchievementsManager(this);
        this.dailyRewardService = new DailyRewardService(this);

        this.statsManager = new StatsManager(this);

        this.achievementService = new AchievementService(this);

        MigrationService migrationService = new MigrationService(this);
        migrationService.runMigrationIfNeeded();

        this.permissionManager = new PermissionManager();
        this.permissionManager.initialize(this);

        SkillsIntegration.initialize();

        this.kitsManager = new KitsManager(this);
        this.kitsManager.initialize();

        this.autoMessengerManager = new AutoMessengerManager(this);
        this.autoMessengerManager.initialize();

        this.playerSessionListener = new PlayerSessionListener(this);
        this.playerSessionListener.register();

        this.achievementEventListener = new AchievementEventListener(this);
        this.achievementEventListener.register();

        this.ecsStatisticsListener = new EcsStatisticsListener(this);
        this.ecsStatisticsListener.register();

        startScheduledTasks();

        this.getCommandRegistry().registerCommand(new EconomyCommand(this.getName(), this.getManifest().getVersion().toString()));
        this.getCommandRegistry().registerCommand(new AuctionHouseCommand());
        this.getCommandRegistry().registerCommand(new AuctionHouseCommand("auctionhouse"));
        this.getCommandRegistry().registerCommand(new ShopCommand());
        this.getCommandRegistry().registerCommand(new BalanceCommand());
        this.getCommandRegistry().registerCommand(new BalanceTopCommand());
        this.getCommandRegistry().registerCommand(new PayCommand());
        this.getCommandRegistry().registerCommand(new EcoCommand());
        this.getCommandRegistry().registerCommand(new SellAllCommand());
        this.getCommandRegistry().registerCommand(new PlaytimeCommand());
        this.getCommandRegistry().registerCommand(new GemsCommand());
        this.getCommandRegistry().registerCommand(new RewardsCommand());
        this.getCommandRegistry().registerCommand(new StoreCommand());
        this.getCommandRegistry().registerCommand(new NametagsCommand());

        LOGGER.atInfo().log("Economy plugin setup complete!");
    }

    private void startScheduledTasks() {
        scheduler = Executors.newScheduledThreadPool(1);

        int timerInterval = configManager.getConfig().auctionHouse.timerIntervalSeconds;
        scheduler.scheduleAtFixedRate(() -> {
            try {

                for (AuctionDataManager manager : auctionManagers.values()) {
                    manager.processExpiredAuctions();
                }

                if (auctionDataManager != null) {
                    auctionDataManager.processExpiredAuctions();
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Error processing expired auctions: " + e.getMessage());
            }
        }, timerInterval, timerInterval, TimeUnit.SECONDS);

        scheduler.scheduleAtFixedRate(() -> {
            try {

                for (PlayerDataManager manager : playerManagers.values()) {
                    manager.saveAll();
                }

                if (playerDataManager != null) {
                    playerDataManager.saveAll();
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Error saving player data: " + e.getMessage());
            }
        }, 5, 5, TimeUnit.MINUTES);

        scheduler.scheduleAtFixedRate(() -> {
            try {
                for (AuctionDataManager manager : auctionManagers.values()) {
                    manager.cleanupOldListings();
                }
                if (auctionDataManager != null) {
                    auctionDataManager.cleanupOldListings();
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Error cleaning up listings: " + e.getMessage());
            }
        }, 1, 24, TimeUnit.HOURS);

        PremiumCurrencyConfig premiumConfig = configManager.getConfig().premiumCurrency;
        if (premiumConfig != null && premiumConfig.enabled && premiumConfig.passiveRewardsEnabled) {
            int intervalMinutes = premiumConfig.passiveRewardIntervalMinutes;
            long rewardAmount = premiumConfig.passiveRewardAmount;

            scheduler.scheduleAtFixedRate(() -> {
                try {
                    if (globalPlayerDataManager == null) return;

                    var onlinePlayers = globalPlayerDataManager.getOnlinePlayers();
                    for (String username : onlinePlayers) {
                        globalPlayerDataManager.addPremiumBalance(username, rewardAmount);
                    }

                    if (!onlinePlayers.isEmpty()) {
                        LOGGER.atInfo().log("Awarded " + rewardAmount + " " + premiumConfig.name
                            + " to " + onlinePlayers.size() + " online players.");
                    }
                } catch (Exception e) {
                    LOGGER.atWarning().log("Error awarding passive premium currency: " + e.getMessage());
                }
            }, intervalMinutes, intervalMinutes, TimeUnit.MINUTES);

            LOGGER.atInfo().log("Passive " + premiumConfig.name + " rewards enabled: "
                + rewardAmount + " every " + intervalMinutes + " minutes.");
        }

        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (globalPlayerDataManager != null) {
                    globalPlayerDataManager.saveAll();
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Error saving global player data: " + e.getMessage());
            }
        }, 5, 5, TimeUnit.MINUTES);

        scheduler.scheduleAtFixedRate(() -> {
            try {
                AchievementService achievementService = AchievementService.getInstance();
                if (achievementService == null || globalPlayerDataManager == null) return;
                for (String username : globalPlayerDataManager.getOnlinePlayers()) {
                    achievementService.checkStatAchievements(username);
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("Error checking playtime achievements: " + e.getMessage());
            }
        }, 5, 5, TimeUnit.MINUTES);

        LOGGER.atInfo().log("Scheduled tasks started.");
    }

    public void onDisable() {
        LOGGER.atInfo().log("Shutting down Economy plugin...");

        if (playerSessionListener != null) {
            playerSessionListener.unregister();
        }

        if (achievementEventListener != null) {
            achievementEventListener.unregister();
        }

        if (ecsStatisticsListener != null) {
            ecsStatisticsListener.unregister();
        }

        if (kitsManager != null) {
            kitsManager.shutdown();
        }
        if (autoMessengerManager != null) {
            autoMessengerManager.shutdown();
        }

        if (statsManager != null) {
            statsManager.shutdown();
        }

        if (achievementService != null) {
            achievementService.saveAll();
        }

        if (globalPlayerDataManager != null) {
            for (String username : globalPlayerDataManager.getOnlinePlayers()) {
                globalPlayerDataManager.endSession(username);
            }
            globalPlayerDataManager.saveAll();
        }

        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
        }

        for (PlayerDataManager manager : playerManagers.values()) {
            manager.saveAll();
        }

        if (playerDataManager != null) {
            playerDataManager.saveAll();
        }

        for (AuctionDataManager manager : auctionManagers.values()) {
            manager.save();
        }

        if (auctionDataManager != null) {
            auctionDataManager.save();
        }

        if (shopDataManager != null) {
            shopDataManager.save();
        }

        if (rankDataManager != null) {
            rankDataManager.save();
        }

        if (nametagManager != null) {
            nametagManager.save();
        }

        LOGGER.atInfo().log("Economy plugin shutdown complete.");
    }

    public static EconomyPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    @Deprecated
    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    @Deprecated
    public AuctionDataManager getAuctionDataManager() {
        return auctionDataManager;
    }

    public PlayerDataManager getPlayerManager(String worldId) {
        DebugLogger.log("EconomyPlugin", "getPlayerManager(worldId=" + worldId + ") called");
        DebugLogger.logThread("EconomyPlugin", "getPlayerManager");
        boolean exists = playerManagers.containsKey(worldId);
        DebugLogger.log("EconomyPlugin", "PlayerManager for '" + worldId + "' exists: " + exists);
        PlayerDataManager pdm = playerManagers.computeIfAbsent(worldId, id -> {
            DebugLogger.logAlways("EconomyPlugin", "CREATING NEW PlayerDataManager for world '" + id + "'");
            return new PlayerDataManager(this, id);
        });
        DebugLogger.log("EconomyPlugin", "getPlayerManager returning: " + pdm);
        return pdm;
    }

    public PlayerDataManager getPlayerManager(Store<EntityStore> store) {
        DebugLogger.log("EconomyPlugin", "getPlayerManager(store) called");
        String worldId = WorldUtils.getWorldId(store);
        DebugLogger.log("EconomyPlugin", "WorldUtils.getWorldId returned: " + worldId);
        return getPlayerManager(worldId);
    }

    public AuctionDataManager getAuctionManager(String worldId) {
        DebugLogger.log("EconomyPlugin", "getAuctionManager(worldId=" + worldId + ") called");
        DebugLogger.logThread("EconomyPlugin", "getAuctionManager");
        boolean exists = auctionManagers.containsKey(worldId);
        DebugLogger.log("EconomyPlugin", "AuctionManager for '" + worldId + "' exists: " + exists);
        AuctionDataManager adm = auctionManagers.computeIfAbsent(worldId, id -> {
            DebugLogger.logAlways("EconomyPlugin", "CREATING NEW AuctionDataManager for world '" + id + "'");
            return new AuctionDataManager(this, id);
        });
        DebugLogger.log("EconomyPlugin", "getAuctionManager returning: " + adm);
        return adm;
    }

    public AuctionDataManager getAuctionManager(Store<EntityStore> store) {
        DebugLogger.log("EconomyPlugin", "getAuctionManager(store) called");
        String worldId = WorldUtils.getWorldId(store);
        DebugLogger.log("EconomyPlugin", "WorldUtils.getWorldId returned: " + worldId);
        return getAuctionManager(worldId);
    }

    public Map<String, PlayerDataManager> getAllPlayerManagers() {
        return playerManagers;
    }

    public Map<String, AuctionDataManager> getAllAuctionManagers() {
        return auctionManagers;
    }

    public record PlayerLookupResult(PlayerDataManager manager, PlayerData data) {}

    public PlayerLookupResult findPlayerByName(String playerName) {

        for (PlayerDataManager manager : playerManagers.values()) {
            PlayerData data = manager.getPlayerByName(playerName);
            if (data != null) {
                return new PlayerLookupResult(manager, data);
            }
        }

        if (playerDataManager != null) {
            PlayerData data = playerDataManager.getPlayerByName(playerName);
            if (data != null) {
                return new PlayerLookupResult(playerDataManager, data);
            }
        }

        return null;
    }

    public PlayerDataManager getFirstAvailablePlayerManager() {

        if (!playerManagers.isEmpty()) {
            return playerManagers.values().iterator().next();
        }

        return playerDataManager;
    }

    public ShopDataManager getShopDataManager() {
        return shopDataManager;
    }

    public RankDataManager getRankDataManager() {
        return rankDataManager;
    }

    public GlobalPlayerDataManager getGlobalPlayerDataManager() {
        return globalPlayerDataManager;
    }

    public PlaytimeRewardsManager getPlaytimeRewardsManager() {
        return playtimeRewardsManager;
    }

    public File getDataFolder() {
        return this.init.getDataDirectory().toFile();
    }

    public InputStream getResource(String path) {
        return getClass().getClassLoader().getResourceAsStream(path);
    }

    public DailyRewardsManager getDailyRewardsManager() {
        return dailyRewardsManager;
    }

    public AchievementsManager getAchievementsManager() {
        return achievementsManager;
    }

    public DailyRewardService getDailyRewardService() {
        return dailyRewardService;
    }

    public AchievementService getAchievementService() {
        return achievementService;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

    public StoreRanksManager getStoreRanksManager() {
        return storeRanksManager;
    }

    public LootcratesManager getLootcratesManager() {
        return lootcratesManager;
    }

    public CosmeticsManager getCosmeticsManager() {
        return cosmeticsManager;
    }

    public KitsManager getKitsManager() {
        return kitsManager;
    }

    public NametagManager getNametagManager() {
        return nametagManager;
    }

    public AutoMessengerManager getAutoMessengerManager() {
        return autoMessengerManager;
    }

    public void reloadAll() {
        LOGGER.atInfo().log("Reloading all configurations...");

        configManager.reloadConfig();

        shopDataManager.reload();

        if (rankDataManager != null) rankDataManager.reload();

        dailyRewardsManager.reload();
        playtimeRewardsManager.reload();
        achievementsManager.reload();

        if (storeRanksManager != null) storeRanksManager.reload();
        if (lootcratesManager != null) lootcratesManager.reload();
        if (cosmeticsManager != null) cosmeticsManager.reload();

        if (nametagManager != null) nametagManager.reload();

        if (kitsManager != null) kitsManager.reload();

        if (autoMessengerManager != null) autoMessengerManager.reload();

        SkillsIntegration.initialize();

        LOGGER.atInfo().log("All configurations reloaded.");
    }
}
