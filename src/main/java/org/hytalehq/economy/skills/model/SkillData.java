package org.hytalehq.economy.skills.model;

public class SkillData {
    private String skillId;
    private int level;
    private long xp;

    public SkillData() {
        this.level = 1;
        this.xp = 0;
    }

    public SkillData(String skillId) {
        this();
        this.skillId = skillId;
    }

    public void addXp(long amount) {
        this.xp += amount;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public void incrementLevel() {
        this.level++;
    }

    public String getSkillId() { return skillId; }
    public void setSkillId(String skillId) { this.skillId = skillId; }

    public int getLevel() { return level; }

    public long getXp() { return xp; }
    public void setXp(long xp) { this.xp = xp; }
}
