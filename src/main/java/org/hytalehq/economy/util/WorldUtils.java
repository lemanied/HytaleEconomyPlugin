package org.hytalehq.economy.util;

import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class WorldUtils {

    private WorldUtils() {

    }

    public static String getWorldId(Store<EntityStore> store) {
        if (store == null) {
            return "default";
        }

        World world = store.getExternalData().getWorld();
        return getWorldId(world);
    }

    public static String getWorldId(World world) {
        if (world == null) {
            return "default";
        }

        String worldName = world.getName();
        if (worldName == null || worldName.isEmpty()) {
            return "default";
        }

        return sanitizeForFilesystem(worldName);
    }

    private static String sanitizeForFilesystem(String name) {
        if (name == null || name.isEmpty()) {
            return "default";
        }

        String sanitized = name.replaceAll("[^a-zA-Z0-9_-]", "_");

        if (sanitized.isEmpty()) {
            return "default";
        }
        if (sanitized.length() > 50) {
            sanitized = sanitized.substring(0, 50);
        }

        return sanitized.toLowerCase();
    }
}
