package org.hytalehq.economy.skills;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.skills.commands.SkillsAdminCommand;
import org.hytalehq.economy.skills.commands.SkillsCommand;
import org.hytalehq.economy.skills.events.BlockPlaceXpSystem;
import org.hytalehq.economy.skills.model.PlayerSkills;
import org.hytalehq.economy.skills.model.SkillType;
import org.hytalehq.economy.skills.model.SkillsConfig;
import org.hytalehq.economy.skills.service.PlaytimeXpService;
import org.hytalehq.economy.skills.service.RewardService;
import org.hytalehq.economy.skills.service.SkillsService;
import org.hytalehq.economy.skills.storage.PlayerDataStore;
import org.hytalehq.economy.skills.util.MessageUtil;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.logging.Level;

public class SkillsManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final EconomyPlugin economyPlugin;
    private Gson gson;
    private SkillsConfig config;

    private PlayerDataStore dataStore;
    private RewardService rewardService;
    private SkillsService skillsService;
    private PlaytimeXpService playtimeXpService;

    public SkillsManager(EconomyPlugin economyPlugin) {
        this.economyPlugin = economyPlugin;
    }

    public void initialize() {
        gson = new GsonBuilder().setPrettyPrinting().create();

        LOGGER.atInfo().log("========================================");
        LOGGER.atInfo().log("Initializing Skills system...");
        LOGGER.atInfo().log("========================================");

        loadConfig();

        dataStore = new PlayerDataStore(this);
        rewardService = new RewardService(this);
        skillsService = new SkillsService(this, dataStore, rewardService);
        playtimeXpService = new PlaytimeXpService(this, dataStore, skillsService);

        economyPlugin.getCommandRegistry().registerCommand(new SkillsCommand(this));
        economyPlugin.getCommandRegistry().registerCommand(new SkillsAdminCommand(this));

        registerEvents();

        LOGGER.atInfo().log("Skills system initialized. Commands: /skills, /skillsadmin");
        LOGGER.atInfo().log("Skills: " + SkillType.values().length + " skill trees");
        LOGGER.atInfo().log("========================================");
    }

    public void start() {
        playtimeXpService.start();
        LOGGER.atInfo().log("Skills playtime XP service started.");
    }

    public void shutdown() {
        LOGGER.atInfo().log("Skills system shutting down...");

        if (playtimeXpService != null) {
            playtimeXpService.stop();
        }

        if (dataStore != null) {
            dataStore.saveAll();
        }

        LOGGER.atInfo().log("Skills system stopped.");
    }

    private void loadConfig() {
        File configFile = new File(getDataDirectory().toFile(), "skills.json");

        if (!configFile.exists()) {
            try {
                configFile.getParentFile().mkdirs();
                var resourceStream = economyPlugin.getResource("skills.json");
                if (resourceStream != null) {
                    java.nio.file.Files.copy(resourceStream, configFile.toPath());
                    LOGGER.atInfo().log("Created default skills.json");
                } else {
                    LOGGER.atWarning().log("Default skills.json resource not found");
                }
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to create default skills config: " + e.getMessage());
            }
        }

        try (FileReader reader = new FileReader(configFile)) {
            config = gson.fromJson(reader, SkillsConfig.class);
            LOGGER.atInfo().log("Skills configuration loaded successfully");
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load skills config: " + e.getMessage());
            config = new SkillsConfig();
        }
    }

    private void registerEvents() {
        LOGGER.atInfo().log("Registering skills events...");

        try {
            economyPlugin.getEntityStoreRegistry().registerSystem(new BlockPlaceXpSystem(this));
            LOGGER.atInfo().log("Block placement XP system registered");
        } catch (Exception e) {
            LOGGER.atWarning().log("Could not register block placement system (API may not be available): " + e.getMessage());
        }

        economyPlugin.getEventRegistry().register(PlayerConnectEvent.class, event -> {
            try {
                PlayerRef player = event.getPlayerRef();
                String uuid = player.getUuid().toString();
                String username = player.getUsername();

                PlayerSkills playerSkills = dataStore.load(uuid);
                playerSkills.setLastKnownName(username);
                playerSkills.updateLoginStreak();

                skillsService.recalculateLevels(uuid);

                playerSkills = dataStore.load(uuid);

                int loginBonus = config.getLoginBonusXp();
                int streakBonus = playerSkills.getLoginStreak() * config.getDailyStreakBonus();
                int totalBonus = loginBonus + streakBonus;

                for (SkillType skillType : SkillType.values()) {
                    skillsService.addXp(uuid, skillType, totalBonus);
                }

                playtimeXpService.playerJoin(uuid);

                player.sendMessage(MessageUtil.colorize(
                    "&a&lWelcome back! &7Login streak: &f" + playerSkills.getLoginStreak() + " days"
                ));
                player.sendMessage(MessageUtil.colorize(
                    "&7You earned &a+" + totalBonus + " XP &7for logging in!"
                ));

                dataStore.save(uuid);

                LOGGER.atInfo().log(
                    username + " joined (Streak: " + playerSkills.getLoginStreak() + " days, Total Level: " + playerSkills.getTotalLevel() + ")"
                );

            } catch (Exception e) {
                LOGGER.atWarning().log("Error handling player connect for skills: " + e.getMessage());
            }
        });

        economyPlugin.getEventRegistry().register(PlayerDisconnectEvent.class, event -> {
            try {
                PlayerRef player = event.getPlayerRef();
                String uuid = player.getUuid().toString();

                playtimeXpService.playerLeave(uuid);

                dataStore.save(uuid);

                LOGGER.atInfo().log(player.getUsername() + " left (skills data saved)");

            } catch (Exception e) {
                LOGGER.atWarning().log("Error handling player disconnect for skills: " + e.getMessage());
            }
        });

        LOGGER.atInfo().log("Skills events registered");
    }

    public HytaleLogger getLogger() {
        return LOGGER;
    }

    public Gson getGson() {
        return gson;
    }

    public SkillsConfig getSkillsConfig() {
        return config;
    }

    public PlayerDataStore getDataStore() {
        return dataStore;
    }

    public SkillsService getSkillsService() {
        return skillsService;
    }

    public RewardService getRewardService() {
        return rewardService;
    }

    public Path getDataDirectory() {
        File dir = new File(economyPlugin.getDataFolder(), "skills");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir.toPath();
    }
}
