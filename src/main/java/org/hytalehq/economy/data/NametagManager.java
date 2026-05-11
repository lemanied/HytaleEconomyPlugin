package org.hytalehq.economy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.util.PrefixHelper;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.stream.Collectors;
import org.hytalehq.economy.config.ConfigPaths;

public class NametagManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static NametagManager instance;

    private final File nametagsFile;
    private List<Nametag> nametags;
    private final Object saveLock = new Object();

    public NametagManager(EconomyPlugin plugin) {

        ConfigPaths.ensureParentDirs(plugin.getDataFolder(), ConfigPaths.CONFIG_NAMETAGS);
        this.nametagsFile = ConfigPaths.getFile(plugin.getDataFolder(), ConfigPaths.CONFIG_NAMETAGS);
        this.nametags = new ArrayList<>();
        load();
        instance = this;
        LOGGER.atInfo().log("NametagManager loaded " + nametags.size() + " nametags.");
    }

    public static NametagManager getInstance() {
        return instance;
    }

    public List<Nametag> getAllNametags() {
        return new ArrayList<>(nametags);
    }

    public Nametag getById(String id) {
        if (id == null) return null;
        return nametags.stream()
                .filter(t -> t.getId().equalsIgnoreCase(id))
                .findFirst().orElse(null);
    }

    public List<Nametag> getTagsForAchievement(String achievementId) {
        if (achievementId == null) return List.of();
        return nametags.stream()
                .filter(t -> achievementId.equals(t.getAchievementId()))
                .collect(Collectors.toList());
    }

    public Nametag createNametag(String id, String name, String prefix,
                                 List<String> commands, List<String> removeCommands,
                                 long price, String currencyType, String achievementId) {
        if (getById(id) != null) return null;
        Nametag tag = new Nametag(id, name, prefix, commands, removeCommands, price, currencyType, achievementId);
        nametags.add(tag);
        save();
        LOGGER.atInfo().log("Created nametag: " + name + " (" + id + ")");
        return tag;
    }

    public boolean updateNametag(String id, String name, String prefix,
                                 List<String> commands, List<String> removeCommands,
                                 long price, String currencyType, String achievementId) {
        Nametag tag = getById(id);
        if (tag == null) return false;
        tag.setName(name);
        tag.setPrefix(prefix);
        tag.setCommands(commands);
        tag.setRemoveCommands(removeCommands);
        tag.setPrice(price);
        tag.setCurrencyType(currencyType);
        tag.setAchievementId(achievementId);
        save();
        LOGGER.atInfo().log("Updated nametag: " + name + " (" + id + ")");
        return true;
    }

    public boolean deleteNametag(String tagId) {
        Nametag tag = getById(tagId);
        if (tag == null) return false;

        removeTagFromAllPlayers(tagId, tag);

        nametags.remove(tag);
        save();
        LOGGER.atInfo().log("Deleted nametag: " + tagId);
        return true;
    }

    public boolean applyTag(String username, String tagId) {
        Nametag tag = getById(tagId);
        if (tag == null) return false;

        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        GlobalPlayerData data = gpdm.getOrCreatePlayer(username);

        if (!data.hasTag(tagId)) return false;

        String currentTagId = data.getCurrentTag();
        if (currentTagId != null && !currentTagId.equals(tagId)) {
            removeCurrentTag(username);
        }

        data.setCurrentTag(tagId);
        gpdm.savePlayer(username);

        PrefixHelper.applyPrefix(username);
        LOGGER.atInfo().log("Applied nametag '" + tagId + "' to " + username);
        return true;
    }

    public boolean removeCurrentTag(String username) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        GlobalPlayerData data = gpdm.getPlayer(username);
        if (data == null) return false;

        String currentTagId = data.getCurrentTag();
        if (currentTagId == null) return false;

        data.setCurrentTag(null);
        gpdm.savePlayer(username);

        PrefixHelper.clearUserPrefix(username);
        LOGGER.atInfo().log("Removed nametag from " + username);
        return true;
    }

    private void removeTagFromAllPlayers(String tagId, Nametag tag) {
        GlobalPlayerDataManager gpdm = GlobalPlayerDataManager.getInstance();
        List<GlobalPlayerData> allPlayers = gpdm.getAllPlayersFromDisk();

        for (GlobalPlayerData playerData : allPlayers) {
            boolean changed = false;

            if (playerData.hasTag(tagId)) {

                if (tagId.equals(playerData.getCurrentTag()) && gpdm.isOnline(playerData.getUsername())) {
                    PrefixHelper.clearUserPrefix(playerData.getUsername());
                }
                playerData.removeTag(tagId);
                changed = true;
            }

            if (changed) {
                gpdm.savePlayer(playerData.getUsername());
            }
        }

        LOGGER.atInfo().log("Removed nametag '" + tagId + "' from all players.");
    }

    private void load() {
        if (!nametagsFile.exists()) {
            saveDefaults();
            return;
        }

        try (Reader reader = new FileReader(nametagsFile)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root != null && root.has("nametags")) {
                Type listType = new TypeToken<List<Nametag>>() {}.getType();
                List<Nametag> loaded = GSON.fromJson(root.get("nametags"), listType);
                if (loaded != null) {
                    this.nametags = loaded;
                }
            }
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to load nametags.json: " + e.getMessage());
            saveDefaults();
        }
    }

    private void saveDefaults() {
        this.nametags = createDefaults();
        save();
        LOGGER.atInfo().log("Created default nametags.json.");
    }

    private List<Nametag> createDefaults() {
        List<Nametag> defaults = new ArrayList<>();
        defaults.add(new Nametag("vip_tag", "VIP", "[VIP]",
                List.of(), List.of(),
                -1, "gems", null));
        defaults.add(new Nametag("mvp_tag", "MVP", "[MVP]",
                List.of(), List.of(),
                -1, "gems", null));
        return defaults;
    }

    public void save() {
        synchronized (saveLock) {
            try (Writer writer = new FileWriter(nametagsFile)) {
                JsonObject root = new JsonObject();
                root.add("nametags", GSON.toJsonTree(nametags));
                GSON.toJson(root, writer);
            } catch (IOException e) {
                LOGGER.atWarning().log("Failed to save nametags.json: " + e.getMessage());
            }
        }
    }

    public void reload() {
        load();
        LOGGER.atInfo().log("Reloaded nametags: " + nametags.size() + " tags.");
    }
}
