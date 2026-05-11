package org.hytalehq.economy.migration;

import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.economy.EconomyPlugin;
import org.hytalehq.economy.config.ConfigPaths;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

public class FileStructureMigration {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final String MIGRATION_MARKER = ".structure_migration_v2_complete";

    private final EconomyPlugin plugin;
    private final File dataFolder;
    private int filesMoved = 0;
    private int dirsMoved = 0;

    public FileStructureMigration(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.dataFolder = plugin.getDataFolder();
    }

    public boolean runIfNeeded() {
        File marker = new File(dataFolder, MIGRATION_MARKER);

        if (marker.exists()) {
            LOGGER.atInfo().log("File structure already migrated to v2.");
            return false;
        }

        if (!hasLegacyFiles()) {

            createDirectoryStructure();
            createMarker(marker);
            LOGGER.atInfo().log("No legacy files found. Created new directory structure.");
            return false;
        }

        LOGGER.atInfo().log("Starting file structure migration to v2...");

        try {

            createDirectoryStructure();

            migrateFile(ConfigPaths.LEGACY_CONFIG, ConfigPaths.CONFIG_MAIN);
            migrateFile(ConfigPaths.LEGACY_SHOP, ConfigPaths.CONFIG_SHOP);
            migrateFile(ConfigPaths.LEGACY_DAILY_REWARDS, ConfigPaths.CONFIG_DAILY_REWARDS);
            migrateFile(ConfigPaths.LEGACY_PLAYTIME_REWARDS, ConfigPaths.CONFIG_PLAYTIME_REWARDS);
            migrateFile(ConfigPaths.LEGACY_COSMETICS, ConfigPaths.CONFIG_COSMETICS);
            migrateFile(ConfigPaths.LEGACY_NAMETAGS, ConfigPaths.CONFIG_NAMETAGS);
            migrateFile(ConfigPaths.LEGACY_LOOTCRATES, ConfigPaths.CONFIG_LOOTCRATES);
            migrateFile(ConfigPaths.LEGACY_STORE_RANKS, ConfigPaths.CONFIG_STORE_RANKS);
            migrateFile(ConfigPaths.LEGACY_ACHIEVEMENTS, ConfigPaths.CONFIG_ACHIEVEMENTS);
            migrateFile(ConfigPaths.LEGACY_KITS, ConfigPaths.CONFIG_KITS);
            migrateFile(ConfigPaths.LEGACY_SKILLS, ConfigPaths.CONFIG_SKILLS);

            migrateDirectory(ConfigPaths.LEGACY_ACHIEVEMENTS_DIR, ConfigPaths.DATA_ACHIEVEMENTS_PLAYERS);
            migrateDirectory(ConfigPaths.LEGACY_KITS_DIR, ConfigPaths.DATA_KITS);
            migrateDirectory(ConfigPaths.LEGACY_SKILLS_DIR, ConfigPaths.DATA_SKILLS);
            migrateDirectory(ConfigPaths.LEGACY_GLOBAL_PLAYERS, ConfigPaths.DATA_GLOBAL_PLAYERS);

            createMarker(marker);

            LOGGER.atInfo().log("File structure migration complete! Moved " + filesMoved + " files and " + dirsMoved + " directories.");
            return true;

        } catch (Exception e) {
            LOGGER.atSevere().log("File structure migration failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private boolean hasLegacyFiles() {
        return new File(dataFolder, ConfigPaths.LEGACY_CONFIG).exists() ||
               new File(dataFolder, ConfigPaths.LEGACY_SHOP).exists() ||
               new File(dataFolder, ConfigPaths.LEGACY_ACHIEVEMENTS).exists() ||
               new File(dataFolder, ConfigPaths.LEGACY_GLOBAL_PLAYERS).exists();
    }

    private void createDirectoryStructure() {
        String[] dirs = {
            ConfigPaths.DIR_CONFIG,
            ConfigPaths.DIR_SHOP,
            ConfigPaths.DIR_REWARDS,
            ConfigPaths.DIR_COSMETICS,
            ConfigPaths.DIR_STORE,
            ConfigPaths.DIR_ACHIEVEMENTS,
            ConfigPaths.DATA_ACHIEVEMENTS_PLAYERS,
            ConfigPaths.DIR_KITS,
            ConfigPaths.DATA_KITS,
            ConfigPaths.DIR_SKILLS,
            ConfigPaths.DATA_SKILLS,
            ConfigPaths.DIR_PLAYERS,
            ConfigPaths.DATA_GLOBAL_PLAYERS,
            ConfigPaths.DIR_STATS,
            ConfigPaths.DIR_WORLDS,
            ConfigPaths.DIR_AUTO_MESSENGER
        };

        for (String dir : dirs) {
            File dirFile = new File(dataFolder, dir);
            if (!dirFile.exists()) {
                dirFile.mkdirs();
            }
        }
    }

    private void migrateFile(String legacyPath, String newPath) {
        File legacyFile = new File(dataFolder, legacyPath);
        File newFile = new File(dataFolder, newPath);

        if (!legacyFile.exists()) {
            return;
        }

        if (newFile.exists()) {
            LOGGER.atWarning().log("Cannot migrate " + legacyPath + " -> " + newPath + ": destination exists");
            return;
        }

        File parent = newFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try {
            Files.move(legacyFile.toPath(), newFile.toPath(), StandardCopyOption.ATOMIC_MOVE);
            LOGGER.atInfo().log("  Migrated: " + legacyPath + " -> " + newPath);
            filesMoved++;
        } catch (IOException e) {

            try {
                Files.copy(legacyFile.toPath(), newFile.toPath());
                Files.delete(legacyFile.toPath());
                LOGGER.atInfo().log("  Migrated: " + legacyPath + " -> " + newPath);
                filesMoved++;
            } catch (IOException e2) {
                LOGGER.atWarning().log("  Failed to migrate " + legacyPath + ": " + e2.getMessage());
            }
        }
    }

    private void migrateDirectory(String legacyPath, String newPath) {
        File legacyDir = new File(dataFolder, legacyPath);
        File newDir = new File(dataFolder, newPath);

        if (!legacyDir.exists() || !legacyDir.isDirectory()) {
            return;
        }

        if (newDir.exists() && newDir.list().length > 0) {
            LOGGER.atInfo().log("  Merging " + legacyPath + " into " + newPath);
            mergeDirectories(legacyDir, newDir);

            deleteEmptyDirectory(legacyDir);
            dirsMoved++;
            return;
        }

        File parent = newDir.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try {

            Files.move(legacyDir.toPath(), newDir.toPath(), StandardCopyOption.ATOMIC_MOVE);
            LOGGER.atInfo().log("  Migrated directory: " + legacyPath + " -> " + newPath);
            dirsMoved++;
        } catch (IOException e) {

            try {
                copyDirectory(legacyDir.toPath(), newDir.toPath());
                deleteDirectory(legacyDir.toPath());
                LOGGER.atInfo().log("  Migrated directory: " + legacyPath + " -> " + newPath);
                dirsMoved++;
            } catch (IOException e2) {
                LOGGER.atWarning().log("  Failed to migrate directory " + legacyPath + ": " + e2.getMessage());
            }
        }
    }

    private void mergeDirectories(File source, File dest) {
        File[] files = source.listFiles();
        if (files == null) return;

        for (File file : files) {
            File destFile = new File(dest, file.getName());
            if (file.isDirectory()) {
                if (!destFile.exists()) {
                    destFile.mkdirs();
                }
                mergeDirectories(file, destFile);
                deleteEmptyDirectory(file);
            } else {
                if (!destFile.exists()) {
                    try {
                        Files.move(file.toPath(), destFile.toPath());
                        filesMoved++;
                    } catch (IOException e) {
                        LOGGER.atWarning().log("    Failed to merge file " + file.getName() + ": " + e.getMessage());
                    }
                }
            }
        }
    }

    private void copyDirectory(Path source, Path dest) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path targetDir = dest.resolve(source.relativize(dir));
                Files.createDirectories(targetDir);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, dest.resolve(source.relativize(file)), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void deleteDirectory(Path dir) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path d, IOException exc) throws IOException {
                Files.delete(d);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void deleteEmptyDirectory(File dir) {
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteEmptyDirectory(file);
                    }
                }
            }

            files = dir.listFiles();
            if (files == null || files.length == 0) {
                dir.delete();
            }
        }
    }

    private void createMarker(File marker) {
        try {
            marker.createNewFile();
        } catch (IOException e) {
            LOGGER.atWarning().log("Failed to create migration marker: " + e.getMessage());
        }
    }
}
