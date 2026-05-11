package org.hytalehq.economy.skills.service;

import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.model.SkillsConfig;

import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class RewardService {

    private final SkillsManager plugin;

    public RewardService(SkillsManager plugin) {
        this.plugin = plugin;
    }

    public void grantLevelRewards(String uuid, String skillId, int level) {
        Map<String, Map<String, List<SkillsConfig.RewardConfig>>> allRewards = plugin.getSkillsConfig().getRewards();

        if (allRewards == null || !allRewards.containsKey(skillId)) {
            return;
        }

        Map<String, List<SkillsConfig.RewardConfig>> skillRewards = allRewards.get(skillId);
        String levelKey = String.valueOf(level);

        if (!skillRewards.containsKey(levelKey)) {
            return;
        }

        List<SkillsConfig.RewardConfig> rewards = skillRewards.get(levelKey);

        for (SkillsConfig.RewardConfig reward : rewards) {
            grantReward(uuid, reward);
        }
    }

    private void grantReward(String uuid, SkillsConfig.RewardConfig reward) {
        try {
            if ("item".equals(reward.getType())) {

                plugin.getLogger().at(Level.INFO).log(
                    "Reward queued for " + uuid + ": " + reward.getAmount() + "x " + reward.getId()
                );
            } else if ("currency".equals(reward.getType())) {

                plugin.getLogger().at(Level.INFO).log(
                    "Currency reward queued for " + uuid + ": " + reward.getAmount() + " coins"
                );
            }
        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to grant reward", e);
        }
    }
}
