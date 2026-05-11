package org.hytalehq.economy.kits.persistence;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import org.hytalehq.economy.kits.KitsManager;
import org.hytalehq.economy.kits.model.ClaimState;

import java.io.*;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class JsonFileClaimStore implements KitClaimStore {

    private final KitsManager plugin;
    private final File dataFile;
    private final Map<String, Map<String, ClaimState>> claimStates = new ConcurrentHashMap<>();
    private final Gson gson;

    public JsonFileClaimStore(KitsManager plugin) {
        this.plugin = plugin;
        this.gson = plugin.getGson();
        this.dataFile = new File(plugin.getDataDirectory().toFile(), "claims.json");

        loadData();
    }

    private void loadData() {
        if (!dataFile.exists()) {
            plugin.getLogger().at(Level.INFO).log("No existing claims data found");
            return;
        }

        try (FileReader reader = new FileReader(dataFile)) {
            JsonElement root = gson.fromJson(reader, JsonElement.class);
            if (root == null || !root.isJsonObject()) {
                return;
            }

            JsonObject obj = root.getAsJsonObject();
            if (obj.isEmpty()) {
                return;
            }

            if (isOldFormat(obj)) {
                migrateOldFormat(obj);
            } else {
                loadNewFormat(obj);
            }
        } catch (IOException e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to load claims data", e);
        }
    }

    private boolean isOldFormat(JsonObject obj) {
        for (var entry : obj.entrySet()) {
            JsonElement value = entry.getValue();
            if (value.isJsonObject()) {
                JsonObject inner = value.getAsJsonObject();

                if (inner.has("claimed") || inner.has("lastClaimEpoch") || inner.has("playerUuid")) {
                    return true;
                }
            }
            break;
        }
        return false;
    }

    private void migrateOldFormat(JsonObject obj) {
        Type oldType = new TypeToken<Map<String, ClaimState>>(){}.getType();
        Map<String, ClaimState> oldData = gson.fromJson(obj, oldType);

        if (oldData != null) {
            for (var entry : oldData.entrySet()) {
                Map<String, ClaimState> kitMap = new ConcurrentHashMap<>();
                kitMap.put("starter", entry.getValue());
                claimStates.put(entry.getKey(), kitMap);
            }
            plugin.getLogger().at(Level.INFO).log("Migrated " + oldData.size() + " legacy claim states to per-kit format");
            saveAll();
        }
    }

    private void loadNewFormat(JsonObject obj) {
        Type newType = new TypeToken<Map<String, Map<String, ClaimState>>>(){}.getType();
        Map<String, Map<String, ClaimState>> loaded = gson.fromJson(obj, newType);

        if (loaded != null) {
            for (var entry : loaded.entrySet()) {
                claimStates.put(entry.getKey(), new ConcurrentHashMap<>(entry.getValue()));
            }
            plugin.getLogger().at(Level.INFO).log("Loaded claim states for " + loaded.size() + " players");
        }
    }

    @Override
    public ClaimState getClaimState(String playerUuid, String kitId) {
        Map<String, ClaimState> kitMap = claimStates.get(playerUuid);
        return kitMap != null ? kitMap.get(kitId) : null;
    }

    @Override
    public void saveClaimState(String playerUuid, String kitId, ClaimState state) {
        claimStates.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>())
                   .put(kitId, state);
        saveAll();
    }

    @Override
    public void resetPlayer(String playerUuid) {
        claimStates.remove(playerUuid);
        saveAll();
        plugin.getLogger().at(Level.INFO).log("Reset all kit claims for player: " + playerUuid);
    }

    @Override
    public void resetPlayerKit(String playerUuid, String kitId) {
        Map<String, ClaimState> kitMap = claimStates.get(playerUuid);
        if (kitMap != null) {
            kitMap.remove(kitId);
            if (kitMap.isEmpty()) {
                claimStates.remove(playerUuid);
            }
        }
        saveAll();
        plugin.getLogger().at(Level.INFO).log("Reset kit '" + kitId + "' claim for player: " + playerUuid);
    }

    @Override
    public void resetAll() {
        claimStates.clear();
        saveAll();
        plugin.getLogger().at(Level.INFO).log("Reset all claim states");
    }

    @Override
    public void saveAll() {
        try {
            dataFile.getParentFile().mkdirs();

            try (FileWriter writer = new FileWriter(dataFile)) {
                gson.toJson(claimStates, writer);
            }

            plugin.getLogger().at(Level.FINE).log("Saved claim states to disk");
        } catch (IOException e) {
            plugin.getLogger().at(Level.SEVERE).log("Failed to save claims data", e);
        }
    }
}
