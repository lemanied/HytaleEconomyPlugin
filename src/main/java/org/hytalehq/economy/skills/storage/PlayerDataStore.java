package org.hytalehq.economy.skills.storage;

import com.google.gson.Gson;
import org.hytalehq.economy.skills.SkillsManager;
import org.hytalehq.economy.skills.model.PlayerSkills;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class PlayerDataStore {

    private final SkillsManager plugin;
    private final Gson gson;
    private final Map<String, PlayerSkills> cache;
    private final File dataDirectory;

    public PlayerDataStore(SkillsManager plugin) {
        this.plugin = plugin;
        this.gson = plugin.getGson();
        this.cache = new HashMap<>();
        this.dataDirectory = new File(plugin.getDataDirectory().toFile(), "playerdata");

        if (!dataDirectory.exists()) {
            dataDirectory.mkdirs();
        }
    }

    public PlayerSkills load(String uuid) {
        if (cache.containsKey(uuid)) {
            return cache.get(uuid);
        }

        File playerFile = new File(dataDirectory, uuid + ".json");

        if (!playerFile.exists()) {
            PlayerSkills data = new PlayerSkills();
            data.setUuid(uuid);
            cache.put(uuid, data);
            return data;
        }

        try (FileReader reader = new FileReader(playerFile)) {
            PlayerSkills data = gson.fromJson(reader, PlayerSkills.class);
            cache.put(uuid, data);
            return data;
        } catch (IOException e) {
            plugin.getLogger().at(Level.WARNING).log("Failed to load player data for " + uuid, e);
            PlayerSkills data = new PlayerSkills();
            data.setUuid(uuid);
            cache.put(uuid, data);
            return data;
        }
    }

    public void save(String uuid) {
        PlayerSkills data = cache.get(uuid);
        if (data == null) {
            return;
        }

        File playerFile = new File(dataDirectory, uuid + ".json");

        try (FileWriter writer = new FileWriter(playerFile)) {
            gson.toJson(data, writer);
        } catch (IOException e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to save player data for " + uuid, e);
        }
    }

    public void saveAll() {
        plugin.getLogger().at(Level.INFO).log("Saving all player data...");
        for (String uuid : cache.keySet()) {
            save(uuid);
        }
        plugin.getLogger().at(Level.INFO).log("Saved " + cache.size() + " player data files");
    }

    public PlayerSkills get(String uuid) {
        return cache.get(uuid);
    }

    public Map<String, PlayerSkills> getAllCached() {
        return new HashMap<>(cache);
    }
}
