package org.hytalehq.economy.skills.model;

import java.util.HashMap;
import java.util.Map;

public class PlayerSkills {
    private String uuid;
    private String lastKnownName;
    private Map<String, SkillData> skills;
    private long lastLogin;
    private int loginStreak;
    private long totalPlaytime;
    private int prestigeLevel;

    public PlayerSkills() {
        this.skills = new HashMap<>();
        this.loginStreak = 0;
        this.totalPlaytime = 0;
        this.prestigeLevel = 0;
        initializeSkills();
    }

    public PlayerSkills(String uuid, String username) {
        this();
        this.uuid = uuid;
        this.lastKnownName = username;
    }

    private void initializeSkills() {
        for (SkillType type : SkillType.values()) {
            skills.put(type.getId(), new SkillData(type.getId()));
        }
    }

    public SkillData getSkill(SkillType type) {
        return skills.computeIfAbsent(type.getId(), k -> new SkillData(type.getId()));
    }

    public SkillData getSkill(String skillId) {
        return skills.computeIfAbsent(skillId, k -> new SkillData(skillId));
    }

    public int getTotalLevel() {
        return skills.values().stream()
            .mapToInt(SkillData::getLevel)
            .sum();
    }

    public long getTotalXp() {
        return skills.values().stream()
            .mapToLong(SkillData::getXp)
            .sum();
    }

    public void updateLoginStreak() {
        long now = System.currentTimeMillis();
        long dayInMillis = 24 * 60 * 60 * 1000;

        if (lastLogin > 0) {
            long timeSinceLastLogin = now - lastLogin;
            if (timeSinceLastLogin < dayInMillis * 2) {
                loginStreak++;
            } else {
                loginStreak = 1;
            }
        } else {
            loginStreak = 1;
        }

        lastLogin = now;
    }

    public String getUuid() { return uuid; }
    public void setUuid(String uuid) { this.uuid = uuid; }

    public String getLastKnownName() { return lastKnownName; }
    public void setLastKnownName(String lastKnownName) { this.lastKnownName = lastKnownName; }

    public Map<String, SkillData> getSkills() { return skills; }
    public void setSkills(Map<String, SkillData> skills) { this.skills = skills; }

    public long getLastLogin() { return lastLogin; }
    public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }

    public int getLoginStreak() { return loginStreak; }
    public void setLoginStreak(int loginStreak) { this.loginStreak = loginStreak; }

    public long getTotalPlaytime() { return totalPlaytime; }
    public void setTotalPlaytime(long totalPlaytime) { this.totalPlaytime = totalPlaytime; }

    public int getPrestigeLevel() { return prestigeLevel; }
    public void setPrestigeLevel(int prestigeLevel) { this.prestigeLevel = prestigeLevel; }
}
