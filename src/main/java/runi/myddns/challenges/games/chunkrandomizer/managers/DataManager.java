
package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import runi.myddns.challenges.ChallengeMain;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;

public class DataManager {

    private static final String RESOURCE_PATH =
            "games/chunkrandomizer/gamedata.yml";

    private final ChallengeMain plugin;
    private final File dataFile;

    private FileConfiguration data;

    public DataManager(ChallengeMain plugin) {
        this.plugin = plugin;

        this.dataFile = new File(
                plugin.getDataFolder(),
                RESOURCE_PATH
        );
    }

    public void load() {

        if (!dataFile.exists()) {
            throw new IllegalStateException(
                    "ChunkRandomizer gamedata.yml fehlt: "
                            + dataFile.getPath()
            );
        }

        data = YamlConfiguration.loadConfiguration(dataFile);

        // Bestehende Spielstände ohne Verlust von Fortschritt oder Respawn migrieren.
        boolean changed = false;
        for (String path : new String[] {
                "border.original", "portal-border-originals", "portal-anchors", "game.start-chunk"
        }) {
            if (data.contains(path)) {
                data.set(path, null);
                changed = true;
            }
        }
        if (changed) save();

        plugin.getLogger().info(
                "ChunkRandomizer: GameData geladen."
        );
    }

    public void save() {

        if (data == null) return;

        try {
            data.save(dataFile);

        } catch (IOException ex) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "ChunkRandomizer: GameData konnte nicht gespeichert werden.",
                    ex
            );
        }
    }

    public void saveGameStart(Location location) {

        if (data == null || location == null) return;

        World world = location.getWorld();
        if (world == null) return;

        data.set("game.event-started", true);
        data.set("game.world", world.getName());

        save();
    }

    public boolean isStarted() {
        return data != null
                && data.getBoolean("game.event-started", false);
    }

    public void saveBorder(Location location) {

        if (data == null || location == null) return;

        World world = location.getWorld();

        if (world == null) return;

        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();

        data.set("border.active", true);
        data.set("border.world", world.getName());
        data.set("border.center.x", center.getX());
        data.set("border.center.y", location.getY());
        data.set("border.center.z", center.getZ());
        data.set("border.size", border.getSize());

        save();
    }

    // ============================================================
    // MOB-FORTSCHRITT
    // ============================================================

    public int getCompletedMobs() {

        if (data == null) return 0;

        return Math.max(
                0,
                data.getInt("progress.completed-mobs", 0)
        );
    }

    public void incrementCompletedMobs() {

        if (data == null) return;

        data.set(
                "progress.completed-mobs",
                getCompletedMobs() + 1
        );

        save();
    }

    // ============================================================
// CHUNK-FORTSCHRITT
// ============================================================

    public boolean isChunkProcessed(
            World world,
            int chunkX,
            int chunkZ
    ) {

        if (data == null || world == null) return false;

        return data.contains(
                getChunkPath(world, chunkX, chunkZ)
        );
    }

    public void saveProcessedChunk(
            World world,
            int chunkX,
            int chunkZ,
            Material material
    ) {

        if (data == null || world == null || material == null) return;

        String path = getChunkPath(world, chunkX, chunkZ);

        if (data.contains(path)) return;

        data.set(path, material.name());

        data.set(
                "progress.completed-chunks",
                getCompletedChunks() + 1
        );

        save();
    }

    public int getCompletedChunks() {

        if (data == null) return 0;

        return Math.max(
                0,
                data.getInt("progress.completed-chunks", 0)
        );
    }

    private String getChunkPath(
            World world,
            int chunkX,
            int chunkZ
    ) {

        return "chunks."
                + world.getName()
                + "."
                + chunkX
                + ":"
                + chunkZ;
    }

    public void resetProgress() {

        if (data == null) return;

        data.set("game.event-started", false);
        data.set("game.world", "");

        data.set("border.active", false);
        data.set("border.world", "");
        data.set("border.center.x", 0.0);
        data.set("border.center.y", 0.0);
        data.set("border.center.z", 0.0);
        data.set("border.size", 16.0);

        data.set("timer.seconds", 0L);

        data.set("mob.active", false);
        data.set("mob.uuid", "");
        data.set("mob.type", "");

        data.set("progress.completed-mobs", 0);

        save();
    }

    public void reset() {

        try (InputStream input =
                     plugin.getResource(RESOURCE_PATH)) {

            if (input == null) {
                plugin.getLogger().warning(
                        "ChunkRandomizer: GameData-Resource nicht gefunden."
                );
                return;
            }

            Files.copy(
                    input,
                    dataFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );

            load();

            plugin.getLogger().info(
                    "ChunkRandomizer: GameData zurückgesetzt."
            );

        } catch (IOException ex) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "ChunkRandomizer: GameData-Reset fehlgeschlagen.",
                    ex
            );
        }
    }

    public FileConfiguration getData() {
        return data;
    }
}
