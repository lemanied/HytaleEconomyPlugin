package org.hytalehq.economy.skills.service;

import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.model.PlayerSkills;
import org.hytalehq.economy.skills.model.SkillType;
import org.hytalehq.economy.skills.storage.PlayerDataStore;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class PlaytimeXpService {

    private final SkillsManager plugin;
    private final PlayerDataStore dataStore;
    private final SkillsService skillsService;
    private final Map<String, Long> onlinePlayers;
    private ScheduledExecutorService scheduler;

    public PlaytimeXpService(SkillsManager plugin, PlayerDataStore dataStore, SkillsService skillsService) {
        this.plugin = plugin;
        this.dataStore = dataStore;
        this.skillsService = skillsService;
        this.onlinePlayers = new HashMap<>();
    }

    public void start() {
        int interval = plugin.getSkillsConfig().getPlaytimeXpInterval();

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(this::grantPlaytimeXp, interval, interval, TimeUnit.SECONDS);

        plugin.getLogger().at(Level.INFO).log("Playtime XP service started (interval: " + interval + "s)");
    }

    public void stop() {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
        }
        plugin.getLogger().at(Level.INFO).log("Playtime XP service stopped");
    }

    public void playerJoin(String uuid) {
        onlinePlayers.put(uuid, System.currentTimeMillis());
    }

    public void playerLeave(String uuid) {
        Long joinTime = onlinePlayers.remove(uuid);
        if (joinTime != null) {
            long sessionTime = (System.currentTimeMillis() - joinTime) / 1000;
            PlayerSkills playerSkills = dataStore.load(uuid);
            playerSkills.setTotalPlaytime(playerSkills.getTotalPlaytime() + sessionTime);
            dataStore.save(uuid);
        }
    }

    private void grantPlaytimeXp() {
        try {
            int xpAmount = plugin.getSkillsConfig().getPlaytimeXpAmount();

            for (String uuid : onlinePlayers.keySet()) {

                for (SkillType skillType : SkillType.values()) {
                    skillsService.addXp(uuid, skillType, xpAmount);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Error granting playtime XP", e);
        }
    }
}
