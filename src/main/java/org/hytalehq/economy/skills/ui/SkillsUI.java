package org.hytalehq.economy.skills.ui;

import au.ellie.hyui.builders.*;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.model.PlayerSkills;
import org.hytalehq.economy.skills.model.SkillData;
import org.hytalehq.economy.skills.model.SkillType;
import org.hytalehq.economy.skills.model.SkillsConfig;
import org.hytalehq.economy.skills.util.XpCalculator;

import java.util.logging.Level;

public class SkillsUI {

    private final SkillsManager plugin;
    private final CommandSender player;
    private PageBuilder page;

    public SkillsUI(SkillsManager plugin, CommandSender player) {
        this.plugin = plugin;
        this.player = player;
        buildUI();
    }

    private void buildUI() {
        String uuid = player.getUuid().toString();
        PlayerSkills playerSkills = plugin.getDataStore().load(uuid);

        StringBuilder skillCards = new StringBuilder();

        for (SkillType skillType : SkillType.values()) {
            SkillData skillData = playerSkills.getSkill(skillType);
            SkillsConfig.SkillConfig skillConfig = plugin.getSkillsConfig().getSkills().get(skillType.getId());

            if (skillConfig == null || !skillConfig.isEnabled()) {
                continue;
            }

            long xpToNext = XpCalculator.getXpToNextLevel(
                skillData.getXp(),
                skillData.getLevel(),
                skillConfig.getBaseXp(),
                skillConfig.getXpMultiplier()
            );

            double progress = XpCalculator.getProgressToNextLevel(
                skillData.getXp(),
                skillData.getLevel(),
                skillConfig.getBaseXp(),
                skillConfig.getXpMultiplier()
            );

            String colorHex = getColorHex(skillConfig.getColor());

            skillCards.append(String.format("""
                <div class="skill-card">
                    <div class="skill-header">
                        <div class="skill-info-left">
                            <p class="skill-name" style="color: %s;">%s</p>
                            <p class="skill-level">Level %d / %d</p>
                        </div>
                        <div class="skill-xp-info">
                            <p class="xp-text">%,d XP</p>
                        </div>
                    </div>
                    <div class="progress-container">
                        <progress class="skill-progress" value="%.2f" max="1.0"></progress>
                    </div>
                    <div class="progress-info">
                        <p class="progress-label">%.0f%% - %,d XP to next level</p>
                    </div>
                </div>
                """,
                colorHex,
                skillConfig.getDisplayName(),
                skillData.getLevel(),
                skillConfig.getMaxLevel(),
                skillData.getXp(),
                progress,
                progress * 100,
                xpToNext
            ));
        }

        long hours = playerSkills.getTotalPlaytime() / 3600;
        long minutes = (playerSkills.getTotalPlaytime() % 3600) / 60;

        String html = String.format("""
            <style>
                .menu-container {
                    anchor-width: 550;
                    anchor-height: 700;
                }

                .content {
                    layout-mode: Top;
                    padding: 12;
                }

                .header-section {
                    anchor-height: 65;
                    layout-mode: Left;
                    padding: 10;
                    background-color: rgba(15, 15, 25, 0.95);
                    margin-bottom: 8;
                }

                .header-icon {
                    anchor-width: 45;
                    anchor-height: 45;
                    margin-right: 12;
                }

                .header-info {
                    layout-mode: Top;
                    flex-weight: 1;
                }

                .player-name {
                    font-size: 18;
                    font-weight: bold;
                    color: #ffdd55;
                    margin-bottom: 3;
                }

                .player-stats {
                    font-size: 12;
                    color: #999999;
                }

                .stats-grid {
                    layout-mode: Left;
                    anchor-height: 50;
                    padding: 8;
                    background-color: rgba(25, 25, 35, 0.9);
                    margin-bottom: 10;
                }

                .stat-box {
                    flex-weight: 1;
                    layout-mode: Top;
                    text-align: center;
                }

                .stat-value {
                    font-size: 16;
                    font-weight: bold;
                    color: #ffffff;
                    margin-bottom: 2;
                }

                .stat-label {
                    font-size: 10;
                    color: #777777;
                }

                .skills-grid {
                    layout-mode: Top;
                }

                .skill-card {
                    anchor-height: 75;
                    layout-mode: Top;
                    padding: 10;
                    background-color: rgba(20, 20, 30, 0.95);
                    margin-bottom: 6;
                }

                .skill-header {
                    layout-mode: Left;
                    anchor-height: 28;
                    margin-bottom: 6;
                }

                .skill-info-left {
                    layout-mode: Top;
                    flex-weight: 1;
                }

                .skill-name {
                    font-size: 15;
                    font-weight: bold;
                    margin-bottom: 2;
                }

                .skill-level {
                    font-size: 11;
                    color: #aaaaaa;
                }

                .skill-xp-info {
                    layout-mode: Top;
                    text-align: right;
                }

                .xp-text {
                    font-size: 12;
                    color: #55ff55;
                    font-weight: bold;
                }

                .progress-container {
                    anchor-height: 18;
                    margin-bottom: 4;
                }

                .skill-progress {
                    anchor-height: 18;
                }

                .progress-info {
                    anchor-height: 14;
                }

                .progress-label {
                    font-size: 10;
                    color: #888888;
                    text-align: center;
                }

                .close-button-container {
                    anchor-height: 35;
                    text-align: center;
                    margin-top: 8;
                }
            </style>

            <div class="page-overlay">
                <div class="decorated-container menu-container" data-hyui-title="Skills & Progression">
                    <div class="container-contents content">

                        <!-- Header Section -->
                        <div class="header-section">
                            <div class="header-info">
                                <p class="player-name">%s</p>
                                <p class="player-stats">Prestige Level %d | Login Streak: %d days</p>
                            </div>
                        </div>

                        <!-- Stats Grid -->
                        <div class="stats-grid">
                            <div class="stat-box">
                                <p class="stat-value">%d</p>
                                <p class="stat-label">Total Level</p>
                            </div>
                            <div class="stat-box">
                                <p class="stat-value">%,d</p>
                                <p class="stat-label">Total XP</p>
                            </div>
                            <div class="stat-box">
                                <p class="stat-value">%dh %dm</p>
                                <p class="stat-label">Playtime</p>
                            </div>
                        </div>

                        <!-- Skills Grid -->
                        <div class="skills-grid">
                            %s
                        </div>

                        <!-- Close Button -->
                        <div class="close-button-container">
                            <button id="close-btn" class="back-button">Close</button>
                        </div>

                    </div>
                </div>
            </div>
            """,
            playerSkills.getLastKnownName(),
            playerSkills.getPrestigeLevel(),
            playerSkills.getLoginStreak(),
            playerSkills.getTotalLevel(),
            playerSkills.getTotalXp(),
            hours,
            minutes,
            skillCards.toString()
        );

        page = PageBuilder.detachedPage()
            .withLifetime(CustomPageLifetime.CanDismiss)
            .fromHtml(html);
    }

    public void open() {
        if (!(player instanceof Player playerEntity)) {
            plugin.getLogger().at(Level.WARNING).log("Cannot open UI - player is not a Player entity");
            return;
        }

        Ref<EntityStore> ref = playerEntity.getReference();
        if (ref != null && ref.isValid()) {
            Store<EntityStore> store = ref.getStore();
            World world = store.getExternalData().getWorld();

            world.execute(() -> {
                PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
                if (playerRef != null) {
                    page.open(playerRef, store);
                }
            });
        }
    }

    private String getColorHex(String colorCode) {
        return switch (colorCode) {
            case "&c", "\u00a7c" -> "#ff5555";
            case "&7", "\u00a77" -> "#aaaaaa";
            case "&6", "\u00a76" -> "#ffaa00";
            case "&a", "\u00a7a" -> "#55ff55";
            case "&b", "\u00a7b" -> "#55ffff";
            case "&e", "\u00a7e" -> "#ffff55";
            case "&5", "\u00a75" -> "#ff55ff";
            case "&9", "\u00a79" -> "#5555ff";
            case "&d", "\u00a7d" -> "#ff55ff";
            case "&f", "\u00a7f" -> "#ffffff";
            default -> "#ffffff";
        };
    }
}
