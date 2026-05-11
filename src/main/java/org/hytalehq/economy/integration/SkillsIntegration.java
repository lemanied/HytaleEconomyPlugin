package org.hytalehq.economy.integration;

import com.hypixel.hytale.logger.HytaleLogger;

import java.lang.reflect.Method;
import java.util.Optional;

public class SkillsIntegration {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static SkillsIntegration instance;

    private boolean initialized = false;
    private boolean available = false;

    private Object skillsPluginInstance;
    private Method getPlayerManagerMethod;
    private Method getPlayerByNameMethod;
    private Method getSkillMethod;
    private Method getSkillLevelMethod;
    private Method getSkillPrestigeMethod;
    private Method getSkillTotalXPMethod;
    private Method getSkillQuestTierMethod;
    private Object[] skillTypeValues;

    private SkillsIntegration() {
    }

    public static void initialize() {
        instance = new SkillsIntegration();
        LOGGER.atInfo().log("SkillsIntegration ready (will discover Skills plugin on first use).");
    }

    public static SkillsIntegration getInstance() {
        return instance;
    }

    public boolean isAvailable() {
        ensureInitialized();
        return available;
    }

    private synchronized void ensureInitialized() {
        if (initialized) return;
        initialized = true;

        try {

            Class<?> skillsPluginClass = Class.forName("org.hytalehq.skillsplugin.SkillsPlugin");
            Method getInstanceMethod = skillsPluginClass.getMethod("getInstance");
            skillsPluginInstance = getInstanceMethod.invoke(null);

            if (skillsPluginInstance == null) {
                LOGGER.atInfo().log("Skills plugin class found but not initialized.");
                return;
            }

            getPlayerManagerMethod = skillsPluginClass.getMethod("getPlayerManager");

            Class<?> playerManagerClass = Class.forName("org.hytalehq.skillsplugin.player.SkillPlayerManager");
            getPlayerByNameMethod = playerManagerClass.getMethod("getPlayerByName", String.class);

            Class<?> skillPlayerClass = Class.forName("org.hytalehq.skillsplugin.player.SkillPlayer");
            Class<?> skillTypeClass = Class.forName("org.hytalehq.skillsplugin.skill.SkillType");
            getSkillMethod = skillPlayerClass.getMethod("getSkill", skillTypeClass);

            Class<?> skillClass = Class.forName("org.hytalehq.skillsplugin.skill.Skill");
            getSkillLevelMethod = skillClass.getMethod("getLevel");
            getSkillPrestigeMethod = skillClass.getMethod("getPrestige");
            getSkillTotalXPMethod = skillClass.getMethod("getTotalXP");
            getSkillQuestTierMethod = skillClass.getMethod("getQuestTier");

            Method valuesMethod = skillTypeClass.getMethod("values");
            skillTypeValues = (Object[]) valuesMethod.invoke(null);

            available = true;
            LOGGER.atInfo().log("SkillsIntegration connected to Skills plugin (" + skillTypeValues.length + " skill types).");

        } catch (ClassNotFoundException e) {
            LOGGER.atInfo().log("Skills plugin not found — skill achievements will show 0 progress.");
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to connect to Skills plugin: " + e.getMessage());
        }
    }

    private Object getSkillPlayer(String username) {
        ensureInitialized();
        if (!available) return null;

        try {
            Object playerManager = getPlayerManagerMethod.invoke(skillsPluginInstance);
            if (playerManager == null) return null;

            @SuppressWarnings("unchecked")
            Optional<Object> optionalPlayer = (Optional<Object>) getPlayerByNameMethod.invoke(playerManager, username);
            return optionalPlayer.orElse(null);
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to get skill player for " + username + ": " + e.getMessage());
            return null;
        }
    }

    private Object getSkillObject(Object skillPlayer, String skillName) {
        if (skillPlayer == null) return null;

        try {
            Object skillType = findSkillType(skillName);
            if (skillType == null) return null;
            return getSkillMethod.invoke(skillPlayer, skillType);
        } catch (Exception e) {
            return null;
        }
    }

    private Object findSkillType(String name) {
        if (skillTypeValues == null) return null;
        for (Object st : skillTypeValues) {
            if (((Enum<?>) st).name().equalsIgnoreCase(name)) {
                return st;
            }
        }
        return null;
    }

    public long getSkillLevel(String username, String skillName) {
        Object player = getSkillPlayer(username);
        Object skill = getSkillObject(player, skillName);
        if (skill == null) return 0;

        try {
            return ((Number) getSkillLevelMethod.invoke(skill)).longValue();
        } catch (Exception e) {
            return 0;
        }
    }

    public long getSkillPrestige(String username, String skillName) {
        Object player = getSkillPlayer(username);
        Object skill = getSkillObject(player, skillName);
        if (skill == null) return 0;

        try {
            return ((Number) getSkillPrestigeMethod.invoke(skill)).longValue();
        } catch (Exception e) {
            return 0;
        }
    }

    public long getTotalXPAllSkills(String username) {
        Object player = getSkillPlayer(username);
        if (player == null) return 0;

        long total = 0;
        for (Object skillType : skillTypeValues) {
            try {
                Object skill = getSkillMethod.invoke(player, skillType);
                total += ((Number) getSkillTotalXPMethod.invoke(skill)).longValue();
            } catch (Exception e) {

            }
        }
        return total;
    }

    public long getHighestSkillLevel(String username) {
        Object player = getSkillPlayer(username);
        if (player == null) return 0;

        long highest = 0;
        for (Object skillType : skillTypeValues) {
            try {
                Object skill = getSkillMethod.invoke(player, skillType);
                long level = ((Number) getSkillLevelMethod.invoke(skill)).longValue();
                if (level > highest) highest = level;
            } catch (Exception e) {

            }
        }
        return highest;
    }

    public long getLowestSkillLevel(String username) {
        Object player = getSkillPlayer(username);
        if (player == null) return 0;

        long lowest = Long.MAX_VALUE;
        for (Object skillType : skillTypeValues) {
            try {
                Object skill = getSkillMethod.invoke(player, skillType);
                long level = ((Number) getSkillLevelMethod.invoke(skill)).longValue();
                if (level < lowest) lowest = level;
            } catch (Exception e) {
                return 0;
            }
        }
        return lowest == Long.MAX_VALUE ? 0 : lowest;
    }

    public long getHighestPrestige(String username) {
        Object player = getSkillPlayer(username);
        if (player == null) return 0;

        long highest = 0;
        for (Object skillType : skillTypeValues) {
            try {
                Object skill = getSkillMethod.invoke(player, skillType);
                long prestige = ((Number) getSkillPrestigeMethod.invoke(skill)).longValue();
                if (prestige > highest) highest = prestige;
            } catch (Exception e) {

            }
        }
        return highest;
    }

    public long getCountSkillsPrestiged(String username) {
        Object player = getSkillPlayer(username);
        if (player == null) return 0;

        long count = 0;
        for (Object skillType : skillTypeValues) {
            try {
                Object skill = getSkillMethod.invoke(player, skillType);
                long prestige = ((Number) getSkillPrestigeMethod.invoke(skill)).longValue();
                if (prestige >= 1) count++;
            } catch (Exception e) {

            }
        }
        return count;
    }

    public long getTotalQuestTiers(String username) {
        Object player = getSkillPlayer(username);
        if (player == null) return 0;

        long total = 0;
        for (Object skillType : skillTypeValues) {
            try {
                Object skill = getSkillMethod.invoke(player, skillType);
                total += ((Number) getSkillQuestTierMethod.invoke(skill)).longValue();
            } catch (Exception e) {

            }
        }
        return total;
    }
}
