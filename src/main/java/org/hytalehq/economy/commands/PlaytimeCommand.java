package org.hytalehq.economy.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.models.PremiumCurrencyConfig;
import org.hytalehq.economy.data.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.hypixel.hytale.server.core.command.commands.player.inventory.InventorySeeCommand.MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD;

public class PlaytimeCommand extends BaseEconomyCommand {

    public PlaytimeCommand() {
        super("playtime", "View playtime and claim rewards");
        requirePermission("economy.command.playtime");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        String[] args = parseArgs(context, "playtime");

        var sender = context.sender();
        if (!(sender instanceof Player player)) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
            return CompletableFuture.completedFuture(null);
        }

        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();

        return CompletableFuture.runAsync(() -> {
            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (playerRef == null) {
                context.sendMessage(MESSAGE_COMMANDS_ERRORS_PLAYER_NOT_IN_WORLD);
                return;
            }

            String username = playerRef.getUsername();
            GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
            PlaytimeRewardsManager prm = PlaytimeRewardsManager.getInstance();

            if (gpdm == null || prm == null) {
                context.sendMessage(Message.raw("Playtime system is not available."));
                return;
            }

            gpdm.getOrCreatePlayer(playerRef.getUuid(), username);

            if (args.length == 0) {

                showPlaytime(context, username, gpdm, prm, true);
            } else if (args[0].equalsIgnoreCase("claim")) {

                if (args.length > 1) {
                    claimReward(context, username, args[1], gpdm, prm, store);
                } else {
                    claimAllRewards(context, username, gpdm, prm, store);
                }
            } else {

                String targetName = args[0];
                GlobalPlayerData targetData = gpdm.getPlayer(targetName);
                if (targetData == null) {
                    context.sendMessage(Message.raw("Player '" + targetName + "' not found."));
                } else {
                    showPlaytime(context, targetData.getUsername(), gpdm, prm, false);
                }
            }
        }, world);
    }

    private void showPlaytime(CommandContext context, String username,
                              GlobalPlayerDataManager gpdm, PlaytimeRewardsManager prm,
                              boolean isOwnPlaytime) {
        GlobalPlayerData data = gpdm.getPlayer(username);
        if (data == null) {
            context.sendMessage(Message.raw("Player not found."));
            return;
        }

        if (isOwnPlaytime && data.hasActiveSession()) {
            gpdm.updatePlaytime(username);
        }

        long totalMinutes = gpdm.getTotalPlaytime(username);
        String formattedTime = formatPlaytime(totalMinutes);
        String displayName = data.getLastKnownName() != null ? data.getLastKnownName() : username;

        if (isOwnPlaytime) {
            context.sendMessage(Message.raw("--- Your Playtime ---"));
        } else {
            context.sendMessage(Message.raw("--- " + displayName + "'s Playtime ---"));
        }
        context.sendMessage(Message.raw("Total Playtime: " + formattedTime));

        PlaytimeReward nextReward = prm.getNextReward(username);
        if (nextReward != null) {
            if (totalMinutes >= nextReward.getRequiredMinutes()) {

                context.sendMessage(Message.raw("Ready to claim: " + nextReward.getName()
                    + " (use /playtime claim)"));
            } else {
                long remaining = nextReward.getRequiredMinutes() - totalMinutes;
                context.sendMessage(Message.raw("Next Reward: " + nextReward.getName()
                    + " (" + formatPlaytime(remaining) + " remaining)"));
            }
        } else {
            context.sendMessage(Message.raw("All playtime rewards claimed!"));
        }

        List<PlaytimeReward> unclaimed = prm.getUnclaimedRewards(username);
        if (!unclaimed.isEmpty()) {
            context.sendMessage(Message.raw("Unclaimed Rewards: " + unclaimed.size()
                + " (use /playtime claim)"));
        }
    }

    private void claimAllRewards(CommandContext context, String username,
                                  GlobalPlayerDataManager gpdm, PlaytimeRewardsManager prm,
                                  Store<EntityStore> store) {

        gpdm.updatePlaytime(username);

        List<PlaytimeReward> unclaimed = prm.getUnclaimedRewards(username);
        if (unclaimed.isEmpty()) {
            context.sendMessage(Message.raw("You have no unclaimed rewards."));
            return;
        }

        int claimedCount = 0;
        for (PlaytimeReward reward : unclaimed) {
            giveReward(context, username, reward, gpdm, store);
            claimedCount++;
        }

        context.sendMessage(Message.raw("Claimed " + claimedCount + " reward(s)!"));
    }

    private void claimReward(CommandContext context, String username, String rewardId,
                             GlobalPlayerDataManager gpdm, PlaytimeRewardsManager prm,
                             Store<EntityStore> store) {

        gpdm.updatePlaytime(username);

        PlaytimeReward reward = prm.getReward(rewardId);
        if (reward == null) {
            context.sendMessage(Message.raw("Reward '" + rewardId + "' not found."));
            return;
        }

        long totalPlaytime = gpdm.getTotalPlaytime(username);
        if (totalPlaytime < reward.getRequiredMinutes()) {
            context.sendMessage(Message.raw("You need "
                + formatPlaytime(reward.getRequiredMinutes() - totalPlaytime)
                + " more playtime for this reward."));
            return;
        }

        if (gpdm.hasClaimedReward(username, rewardId)) {
            context.sendMessage(Message.raw("You have already claimed this reward."));
            return;
        }

        giveReward(context, username, reward, gpdm, store);
        context.sendMessage(Message.raw("Claimed reward: " + reward.getName() + "!"));
    }

    private void giveReward(CommandContext context, String username, PlaytimeReward reward,
                            GlobalPlayerDataManager gpdm, Store<EntityStore> store) {
        PremiumCurrencyConfig premiumConfig = EconomyPlugin.getInstance()
            .getConfigManager().getConfig().premiumCurrency;

        if (reward.getPremiumCurrency() > 0) {
            gpdm.addPremiumBalance(username, reward.getPremiumCurrency());
            String currencyName = premiumConfig != null ? premiumConfig.formatAmount(reward.getPremiumCurrency()) : reward.getPremiumCurrency() + " Gems";
            context.sendMessage(Message.raw("  + " + currencyName));
        }

        if (reward.getNormalCurrency() > 0) {
            PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
            pdm.addBalance(username, reward.getNormalCurrency());
            String symbol = EconomyPlugin.getInstance().getConfigManager().getConfig().currency != null
                ? EconomyPlugin.getInstance().getConfigManager().getConfig().currency.symbol : "◎";
            context.sendMessage(Message.raw("  + " + symbol + reward.getNormalCurrency()));
        }

        if (reward.getItems() != null && !reward.getItems().isEmpty()) {
            PlayerDataManager pdm = EconomyPlugin.getInstance().getPlayerManager(store);
            for (PlaytimeReward.ItemReward item : reward.getItems()) {
                PlayerData.PendingItem pendingItem = new PlayerData.PendingItem(
                    item.itemId,
                    item.itemId,
                    item.quantity,
                    0,
                    "Playtime Reward",
                    "system",
                    "PLAYTIME_REWARD"
                );
                pdm.addPendingItem(username, pendingItem);
                context.sendMessage(Message.raw("  + " + item.quantity + "x " + item.itemId + " (collect from bought items)"));
            }
        }

        gpdm.markRewardClaimed(username, reward.getId());
    }

    private String formatPlaytime(long minutes) {
        if (minutes < 60) {
            return minutes + " minute" + (minutes != 1 ? "s" : "");
        }
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours < 24) {
            if (remainingMinutes == 0) {
                return hours + " hour" + (hours != 1 ? "s" : "");
            }
            return hours + "h " + remainingMinutes + "m";
        }
        long days = hours / 24;
        long remainingHours = hours % 24;
        return days + "d " + remainingHours + "h " + remainingMinutes + "m";
    }

    @Override
    protected void handle(CommandContext context) {

    }
}
