package org.hytalehq.economy.skills.util;

public class XpCalculator {

    public static long getXpForLevel(int level, int baseXp, double multiplier) {
        if (level <= 1) return 0;
        return (long) (baseXp * Math.pow(multiplier, level - 1));
    }

    public static long getTotalXpForLevel(int level, int baseXp, double multiplier) {
        long total = 0;
        for (int i = 2; i <= level; i++) {
            total += getXpForLevel(i, baseXp, multiplier);
        }
        return total;
    }

    public static int getLevelFromXp(long xp, int baseXp, double multiplier, int maxLevel) {
        int level = 1;
        long totalXp = 0;

        while (level < maxLevel) {
            long xpForNextLevel = getXpForLevel(level + 1, baseXp, multiplier);
            if (totalXp + xpForNextLevel > xp) {
                break;
            }
            totalXp += xpForNextLevel;
            level++;
        }

        return level;
    }

    public static double getProgressToNextLevel(long currentXp, int currentLevel, int baseXp, double multiplier) {
        long xpForCurrentLevel = getTotalXpForLevel(currentLevel, baseXp, multiplier);
        long xpForNextLevel = getTotalXpForLevel(currentLevel + 1, baseXp, multiplier);
        long xpNeeded = xpForNextLevel - xpForCurrentLevel;
        long xpProgress = currentXp - xpForCurrentLevel;

        return Math.min(1.0, (double) xpProgress / xpNeeded);
    }

    public static long getXpToNextLevel(long currentXp, int currentLevel, int baseXp, double multiplier) {
        long xpForCurrentLevel = getTotalXpForLevel(currentLevel, baseXp, multiplier);
        long xpForNextLevel = getTotalXpForLevel(currentLevel + 1, baseXp, multiplier);
        long xpNeeded = xpForNextLevel - xpForCurrentLevel;
        long xpProgress = currentXp - xpForCurrentLevel;

        return Math.max(0, xpNeeded - xpProgress);
    }
}
