package org.hytalehq.economy.skills.events;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.event.events.ecs.PlaceBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.model.SkillType;
import org.hytalehq.economy.skills.util.MessageUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class BlockPlaceXpSystem extends EntityEventSystem<EntityStore, PlaceBlockEvent> {

    private final SkillsManager plugin;

    private static final Map<String, BlockXpReward> BLOCK_REWARDS = Map.ofEntries(

        Map.entry("iron", new BlockXpReward(SkillType.MINING, 50)),
        Map.entry("copper", new BlockXpReward(SkillType.MINING, 30)),
        Map.entry("thorium", new BlockXpReward(SkillType.MINING, 80)),
        Map.entry("cobalt", new BlockXpReward(SkillType.MINING, 100)),
        Map.entry("adamantite", new BlockXpReward(SkillType.MINING, 150)),
        Map.entry("coal", new BlockXpReward(SkillType.MINING, 20)),
        Map.entry("diamond", new BlockXpReward(SkillType.MINING, 120)),
        Map.entry("ore", new BlockXpReward(SkillType.MINING, 40)),
        Map.entry("stone", new BlockXpReward(SkillType.MINING, 10)),
        Map.entry("rubble", new BlockXpReward(SkillType.MINING, 10)),

        Map.entry("log", new BlockXpReward(SkillType.WOODCUTTING, 25)),
        Map.entry("wood", new BlockXpReward(SkillType.WOODCUTTING, 25)),
        Map.entry("trunk", new BlockXpReward(SkillType.WOODCUTTING, 25)),
        Map.entry("oak", new BlockXpReward(SkillType.WOODCUTTING, 25)),
        Map.entry("birch", new BlockXpReward(SkillType.WOODCUTTING, 25)),
        Map.entry("pine", new BlockXpReward(SkillType.WOODCUTTING, 30)),

        Map.entry("farmland", new BlockXpReward(SkillType.FARMING, 15)),
        Map.entry("wheat", new BlockXpReward(SkillType.FARMING, 20)),
        Map.entry("carrot", new BlockXpReward(SkillType.FARMING, 20)),
        Map.entry("potato", new BlockXpReward(SkillType.FARMING, 20)),
        Map.entry("hay", new BlockXpReward(SkillType.FARMING, 30)),
        Map.entry("crop", new BlockXpReward(SkillType.FARMING, 20)),
        Map.entry("plant", new BlockXpReward(SkillType.FARMING, 15)),

        Map.entry("workbench", new BlockXpReward(SkillType.CRAFTING, 100)),
        Map.entry("anvil", new BlockXpReward(SkillType.CRAFTING, 150)),
        Map.entry("furnace", new BlockXpReward(SkillType.CRAFTING, 80)),
        Map.entry("chest", new BlockXpReward(SkillType.CRAFTING, 40)),
        Map.entry("crafting", new BlockXpReward(SkillType.CRAFTING, 100)),
        Map.entry("table", new BlockXpReward(SkillType.CRAFTING, 50))
    );

    public BlockPlaceXpSystem(@Nonnull SkillsManager plugin) {
        super(PlaceBlockEvent.class);
        this.plugin = plugin;
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
                       @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer,
                       @Nonnull PlaceBlockEvent event) {
        try {

            Ref<EntityStore> entityRef = archetypeChunk.getReferenceTo(index);
            if (entityRef == null || !entityRef.isValid()) {
                return;
            }

            PlayerRef playerRef = store.getComponent(entityRef, PlayerRef.getComponentType());
            if (playerRef == null) {
                return;
            }

            UUID uuid = playerRef.getUuid();

            String blockType = getBlockType(event);
            if (blockType == null || blockType.isEmpty()) {
                return;
            }

            BlockXpReward reward = findReward(blockType);
            if (reward == null) {
                return;
            }

            plugin.getSkillsService().addXp(uuid.toString(), reward.skillType, reward.xpAmount);

            playerRef.sendMessage(MessageUtil.colorize(
                "&7+&a" + reward.xpAmount + " &7" + reward.skillType.name() + " XP"
            ));

        } catch (Exception e) {
            plugin.getLogger().at(Level.SEVERE).log("Error handling block place XP", e);
        }
    }

    @Override
    @Nullable
    public Query<EntityStore> getQuery() {

        return Archetype.empty();
    }

    private String getBlockType(PlaceBlockEvent event) {
        try {

            String eventString = event.toString();
            plugin.getLogger().at(Level.INFO).log("Block placed - Event: " + eventString);

            return eventString.toLowerCase();
        } catch (Exception e) {
            plugin.getLogger().at(Level.WARNING).log("Could not get block type from event", e);
            return null;
        }
    }

    private BlockXpReward findReward(String blockType) {
        String lowerBlockType = blockType.toLowerCase();

        if (BLOCK_REWARDS.containsKey(lowerBlockType)) {
            return BLOCK_REWARDS.get(lowerBlockType);
        }

        for (Map.Entry<String, BlockXpReward> entry : BLOCK_REWARDS.entrySet()) {
            if (lowerBlockType.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        return null;
    }

    private static class BlockXpReward {
        final SkillType skillType;
        final long xpAmount;

        BlockXpReward(SkillType skillType, long xpAmount) {
            this.skillType = skillType;
            this.xpAmount = xpAmount;
        }
    }
}
