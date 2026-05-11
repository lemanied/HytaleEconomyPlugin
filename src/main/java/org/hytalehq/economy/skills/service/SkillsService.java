package org.hytalehq.economy.skills.service;

import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.model.PlayerSkills;
import org.hytalehq.economy.skills.model.SkillData;
import org.hytalehq.economy.skills.model.SkillType;
import org.hytalehq.economy.skills.model.SkillsConfig;
import org.hytalehq.economy.skills.storage.PlayerDataStore;
import org.hytalehq.economy.skills.util.MessageUtil;
import org.hytalehq.economy.skills.util.XpCalculator;

import java.util.logging.Level;

public class SkillsService {

    private final SkillsManager plugin;
    private final PlayerDataStore dataStore;
    private final RewardService rewardService;

    public SkillsService(SkillsManager plugin, PlayerDataStore dataStore, RewardService rewardService) {
        this.plugin = plugin;
        this.dataStore = dataStore;
        this.rewardService = rewardService;
    }

    public void addXp(String uuid, SkillType skillType, long amount) {
        addXp(uuid, skillType.getId(), amount);
    }

    public void addXp(String uuid, String skillId, long amount) {
        PlayerSkills playerSkills = dataStore.load(uuid);
        SkillData skill = playerSkills.getSkill(skillId);

        SkillsConfig.SkillConfig skillConfig = plugin.getSkillsConfig().getSkills().get(skillId);
        if (skillConfig == null || !skillConfig.isEnabled()) {
            return;
        }

        long finalAmount = (long) (amount * plugin.getSkillsConfig().getXpMultiplier());

        int oldLevel = skill.getLevel();
        long oldXp = skill.getXp();

        skill.addXp(finalAmount);

        int calculatedLevel = XpCalculator.getLevelFromXp(
            skill.getXp(),
            skillConfig.getBaseXp(),
            skillConfig.getXpMultiplier(),
            skillConfig.getMaxLevel()
        );

        if (calculatedLevel != oldLevel) {
            skill.setLevel(calculatedLevel);

            if (calculatedLevel > oldLevel) {
                handleLevelUp(uuid, skillId, oldLevel, calculatedLevel, playerSkills);
            }
        }

        dataStore.save(uuid);
    }

    private void handleLevelUp(String uuid, String skillId, int oldLevel, int newLevel, PlayerSkills playerSkills) {
        SkillsConfig.SkillConfig skillConfig = plugin.getSkillsConfig().getSkills().get(skillId);

        SkillData skill = playerSkills.getSkill(skillId);
        skill.setLevel(newLevel);

        if (plugin.getSkillsConfig().isAnnounceLevelUps()) {
            String message = String.format(
                "%s&e%s &7leveled up &%s%s &7to level &f%d&7!",
                skillConfig.getColor(),
                playerSkills.getLastKnownName(),
                skillConfig.getColor(),
                skillConfig.getDisplayName(),
                newLevel
            );

            plugin.getLogger().at(Level.INFO).log(
                playerSkills.getLastKnownName() + " leveled up " + skillConfig.getDisplayName() + " to " + newLevel
            );
        }

        for (int level = oldLevel + 1; level <= newLevel; level++) {
            rewardService.grantLevelRewards(uuid, skillId, level);

            if (plugin.getSkillsConfig().isAnnounceMilestones() && isMilestone(level)) {
                plugin.getLogger().at(Level.INFO).log(
                    playerSkills.getLastKnownName() + " reached " + skillConfig.getDisplayName() + " level " + level + "!"
                );
            }
        }
    }

    private boolean isMilestone(int level) {
        return level % 10 == 0 || level == 25 || level == 50 || level == 75 || level == 100;
    }

    public int getLevel(String uuid, SkillType skillType) {
        PlayerSkills playerSkills = dataStore.load(uuid);
        return playerSkills.getSkill(skillType).getLevel();
    }

    public long getXp(String uuid, SkillType skillType) {
        PlayerSkills playerSkills = dataStore.load(uuid);
        return playerSkills.getSkill(skillType).getXp();
    }

    public void setLevel(String uuid, SkillType skillType, int level) {
        PlayerSkills playerSkills = dataStore.load(uuid);
        SkillData skill = playerSkills.getSkill(skillType);

        SkillsConfig.SkillConfig skillConfig = plugin.getSkillsConfig().getSkills().get(skillType.getId());
        if (skillConfig == null) {
            return;
        }

        level = Math.min(level, skillConfig.getMaxLevel());
        skill.setLevel(level);

        long totalXp = XpCalculator.getTotalXpForLevel(level, skillConfig.getBaseXp(), skillConfig.getXpMultiplier());
        skill.setXp(totalXp);

        dataStore.save(uuid);
    }

    public boolean prestige(String uuid) {
        PlayerSkills playerSkills = dataStore.load(uuid);

        if (!plugin.getSkillsConfig().isPrestigeEnabled()) {
            return false;
        }

        int totalLevel = playerSkills.getTotalLevel();
        if (totalLevel < plugin.getSkillsConfig().getPrestigeRequirement()) {
            return false;
        }

        for (SkillType type : SkillType.values()) {
            SkillData skill = playerSkills.getSkill(type);
            skill.setLevel(1);
            skill.setXp(0);
        }

        playerSkills.setPrestigeLevel(playerSkills.getPrestigeLevel() + 1);

        dataStore.save(uuid);
        return true;
    }

    public void recalculateLevels(String uuid) {
        PlayerSkills playerSkills = dataStore.load(uuid);

        for (SkillType type : SkillType.values()) {
            SkillData skill = playerSkills.getSkill(type);
            SkillsConfig.SkillConfig skillConfig = plugin.getSkillsConfig().getSkills().get(type.getId());

            if (skillConfig == null || !skillConfig.isEnabled()) {
                continue;
            }

            int correctLevel = XpCalculator.getLevelFromXp(
                skill.getXp(),
                skillConfig.getBaseXp(),
                skillConfig.getXpMultiplier(),
                skillConfig.getMaxLevel()
            );

            if (skill.getLevel() != correctLevel) {
                skill.setLevel(correctLevel);
            }
        }

        dataStore.save(uuid);
    }
}
