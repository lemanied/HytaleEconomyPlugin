package org.hytalehq.economy.util;

import com.hypixel.hytale.logger.HytaleLogger;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.hytalehq.economy.data.GlobalPlayerData;
import org.hytalehq.economy.data.GlobalPlayerDataManager;
import org.hytalehq.economy.data.Nametag;
import org.hytalehq.economy.data.NametagManager;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class PrefixHelper {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final int PREFIX_WEIGHT = 1000;

    public static void applyPrefix(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) return;

        String tagPrefix = null;
        String currentTagId = gpdm.getCurrentTag(username);
        if (currentTagId != null) {
            NametagManager nametagManager = NametagManager.getInstance();
            if (nametagManager != null) {
                Nametag tag = nametagManager.getById(currentTagId);
                if (tag != null) {
                    tagPrefix = tag.getPrefix();
                }
            }
        }

        resolveAndApplyPrefix(username, tagPrefix);
    }

    public static void clearUserPrefix(String username) {
        String command = "lp user " + username + " meta removeprefix " + PREFIX_WEIGHT;
        ConsoleCommandHelper.executeCommands(List.of(command), username);
        LOGGER.atInfo().log("Cleared user prefix override for " + username);
    }

    private static void resolveAndApplyPrefix(String username, String tagPrefix) {
        UUID playerUuid = resolveUuid(username);
        if (playerUuid == null) {

            if (tagPrefix != null && !tagPrefix.isEmpty()) {
                setPrefix(username, tagPrefix);
            }
            return;
        }

        try {
            var lp = LuckPermsProvider.get();

            lp.getUserManager().loadUser(playerUuid).thenAccept(user -> {
                String rankPrefix = extractHighestWeightPrefix(user);
                String combined = buildCombinedPrefix(rankPrefix, tagPrefix);

                if (combined.isEmpty()) {
                    clearUserPrefix(username);
                } else {
                    setPrefix(username, combined);
                }
            }).exceptionally(ex -> {
                LOGGER.atWarning().log("Failed to load LP user for prefix: " + username + ": " + ex.getMessage());

                if (tagPrefix != null && !tagPrefix.isEmpty()) {
                    setPrefix(username, tagPrefix);
                }
                return null;
            });
        } catch (Exception e) {
            LOGGER.atWarning().log("LuckPerms not available for prefix resolution: " + e.getMessage());

            if (tagPrefix != null && !tagPrefix.isEmpty()) {
                setPrefix(username, tagPrefix);
            }
        }
    }

    private static String extractHighestWeightPrefix(User user) {
        if (user == null) return "";

        try {
            return user.getInheritedGroups(QueryOptions.nonContextual()).stream()
                    .filter(g -> {
                        String prefix = g.getCachedData().getMetaData().getPrefix();
                        return prefix != null && !prefix.isEmpty();
                    })
                    .max(Comparator.comparingInt(g -> g.getWeight().orElse(0)))
                    .map(g -> g.getCachedData().getMetaData().getPrefix())
                    .orElse("");
        } catch (Exception e) {
            LOGGER.atWarning().log("Error extracting LP group prefix: " + e.getMessage());
            return "";
        }
    }

    private static void setPrefix(String username, String prefix) {
        String removeCmd = "lp user " + username + " meta removeprefix " + PREFIX_WEIGHT;
        String addCmd = "lp user " + username + " meta addprefix " + PREFIX_WEIGHT + " \"" + prefix + " \"";
        ConsoleCommandHelper.executeCommands(List.of(removeCmd, addCmd), username);
        LOGGER.atInfo().log("Applied prefix for " + username + ": " + prefix);
    }

    private static UUID resolveUuid(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        if (gpdm == null) return null;

        GlobalPlayerData data = gpdm.getPlayer(username);
        if (data == null || data.getUuid() == null) return null;

        try {
            return UUID.fromString(data.getUuid());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String buildCombinedPrefix(String rankPrefix, String tagPrefix) {
        boolean hasRank = rankPrefix != null && !rankPrefix.isEmpty();
        boolean hasTag = tagPrefix != null && !tagPrefix.isEmpty();

        if (hasRank && hasTag) {
            return rankPrefix + "<reset>" + tagPrefix;
        } else if (hasRank) {
            return rankPrefix;
        } else if (hasTag) {
            return tagPrefix;
        }
        return "";
    }
}
