package org.hytalehq.economy.data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PlayerAchievementData {

    private String schemaVersion = "1.0.0";
    private Map<String, Integer> progress;
    private Set<String> unlocked;

    public PlayerAchievementData() {
        this.progress = new HashMap<>();
        this.unlocked = new HashSet<>();
    }

    public int getProgress(String achievementId) {
        if (progress == null) {
            progress = new HashMap<>();
        }
        return progress.getOrDefault(achievementId, 0);
    }

    public void incrementProgress(String achievementId) {
        if (progress == null) {
            progress = new HashMap<>();
        }
        progress.put(achievementId, getProgress(achievementId) + 1);
    }

    public void setProgress(String achievementId, int count) {
        if (progress == null) {
            progress = new HashMap<>();
        }
        progress.put(achievementId, count);
    }

    public boolean isUnlocked(String achievementId) {
        if (unlocked == null) {
            unlocked = new HashSet<>();
        }
        return unlocked.contains(achievementId);
    }

    public void unlock(String achievementId) {
        if (unlocked == null) {
            unlocked = new HashSet<>();
        }
        unlocked.add(achievementId);
    }

    public int getUnlockedCount() {
        if (unlocked == null) {
            return 0;
        }
        return unlocked.size();
    }

    public Map<String, Integer> getProgressMap() {
        if (progress == null) {
            progress = new HashMap<>();
        }
        return progress;
    }

    public void setProgress(Map<String, Integer> progress) {
        this.progress = progress;
    }

    public Set<String> getUnlocked() {
        if (unlocked == null) {
            unlocked = new HashSet<>();
        }
        return unlocked;
    }

    public void setUnlocked(Set<String> unlocked) {
        this.unlocked = unlocked;
    }
}
