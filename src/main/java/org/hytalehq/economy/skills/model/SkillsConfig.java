package org.hytalehq.economy.skills.model;

import java.util.List;
import java.util.Map;

public class SkillsConfig {
    private double xpMultiplier = 1.0;
    private boolean announceLevelUps = true;
    private boolean announceMilestones = true;
    private int playtimeXpInterval = 60;
    private int playtimeXpAmount = 10;
    private int loginBonusXp = 100;
    private int dailyStreakBonus = 50;
    private boolean prestigeEnabled = true;
    private int prestigeRequirement = 100;
    private Map<String, SkillConfig> skills;
    private Map<String, Map<String, List<RewardConfig>>> rewards;

    public static class SkillConfig {
        private boolean enabled = true;
        private int maxLevel = 100;
        private int baseXp = 100;
        private double xpMultiplier = 1.5;
        private String displayName;
        private String icon;
        private String color;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public int getMaxLevel() { return maxLevel; }
        public void setMaxLevel(int maxLevel) { this.maxLevel = maxLevel; }

        public int getBaseXp() { return baseXp; }
        public void setBaseXp(int baseXp) { this.baseXp = baseXp; }

        public double getXpMultiplier() { return xpMultiplier; }
        public void setXpMultiplier(double xpMultiplier) { this.xpMultiplier = xpMultiplier; }

        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }

        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }

        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
    }

    public static class RewardConfig {
        private String type;
        private String id;
        private int amount;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public int getAmount() { return amount; }
        public void setAmount(int amount) { this.amount = amount; }
    }

    public double getXpMultiplier() { return xpMultiplier; }
    public void setXpMultiplier(double xpMultiplier) { this.xpMultiplier = xpMultiplier; }

    public boolean isAnnounceLevelUps() { return announceLevelUps; }
    public void setAnnounceLevelUps(boolean announceLevelUps) { this.announceLevelUps = announceLevelUps; }

    public boolean isAnnounceMilestones() { return announceMilestones; }
    public void setAnnounceMilestones(boolean announceMilestones) { this.announceMilestones = announceMilestones; }

    public int getPlaytimeXpInterval() { return playtimeXpInterval; }
    public void setPlaytimeXpInterval(int playtimeXpInterval) { this.playtimeXpInterval = playtimeXpInterval; }

    public int getPlaytimeXpAmount() { return playtimeXpAmount; }
    public void setPlaytimeXpAmount(int playtimeXpAmount) { this.playtimeXpAmount = playtimeXpAmount; }

    public int getLoginBonusXp() { return loginBonusXp; }
    public void setLoginBonusXp(int loginBonusXp) { this.loginBonusXp = loginBonusXp; }

    public int getDailyStreakBonus() { return dailyStreakBonus; }
    public void setDailyStreakBonus(int dailyStreakBonus) { this.dailyStreakBonus = dailyStreakBonus; }

    public boolean isPrestigeEnabled() { return prestigeEnabled; }
    public void setPrestigeEnabled(boolean prestigeEnabled) { this.prestigeEnabled = prestigeEnabled; }

    public int getPrestigeRequirement() { return prestigeRequirement; }
    public void setPrestigeRequirement(int prestigeRequirement) { this.prestigeRequirement = prestigeRequirement; }

    public Map<String, SkillConfig> getSkills() { return skills; }
    public void setSkills(Map<String, SkillConfig> skills) { this.skills = skills; }

    public Map<String, Map<String, List<RewardConfig>>> getRewards() { return rewards; }
    public void setRewards(Map<String, Map<String, List<RewardConfig>>> rewards) { this.rewards = rewards; }
}
