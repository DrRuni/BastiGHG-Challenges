
package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.world.GameWorldDefinition;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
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

        data.set(
                "game.start-chunk.x",
                location.getBlockX() >> 4
        );

        data.set(
                "game.start-chunk.z",
                location.getBlockZ() >> 4
        );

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

    public void saveOriginalBorder(
            BorderManager borderManager
    ) {
        if (data == null) return;

        BorderManager.BorderState state =
                borderManager.getOriginalBorderState();

        if (state == null) return;

        data.set("border.original.center.x", state.centerX());
        data.set("border.original.center.z", state.centerZ());
        data.set("border.original.size", state.size());
        data.set("border.original.warning-distance", state.warningDistance());
        data.set("border.original.damage-buffer", state.damageBuffer());
        data.set("border.original.damage-amount", state.damageAmount());

        save();
    }

    public void restoreOriginalBorder(
            BorderManager borderManager
    ) {
        if (data == null || !data.contains("border.original.size")) {
            return;
        }

        borderManager.setOriginalBorderState(
                new BorderManager.BorderState(
                        data.getDouble("border.original.center.x"),
                        data.getDouble("border.original.center.z"),
                        data.getDouble("border.original.size"),
                        data.getInt("border.original.warning-distance"),
                        data.getDouble("border.original.damage-buffer"),
                        data.getDouble("border.original.damage-amount")
                )
        );
    }

    public void restoreInactiveBorder() {

        if (data == null || !isStarted()) return;
        if (data.getBoolean("border.active", false)) return;
        if (!data.contains("border.original.size")) return;

        String worldName = data.getString("border.world", "");
        World world = Bukkit.getWorld(worldName);

        if (world == null) return;

        double centerX = data.getDouble("border.original.center.x");
        double centerZ = data.getDouble("border.original.center.z");
        double size = data.getDouble("border.original.size");

        if (!Double.isFinite(centerX)
                || !Double.isFinite(centerZ)
                || !Double.isFinite(size)
                || size <= 0) {
            return;
        }

        WorldBorder border = world.getWorldBorder();

        border.setCenter(centerX, centerZ);
        border.setSize(size);

        border.setWarningDistance(
                data.getInt("border.original.warning-distance")
        );

        border.setDamageBuffer(
                data.getDouble("border.original.damage-buffer")
        );

        border.setDamageAmount(
                data.getDouble("border.original.damage-amount")
        );

        plugin.getLogger().info(
                "ChunkRandomizer: Ursprüngliche WorldBorder wiederhergestellt."
        );
    }


    public void savePortalAnchor(Location location) {
        if (data == null || location == null
                || location.getWorld() == null) {
            return;
        }

        World world = location.getWorld();
        String worldName = world.getName();

        if (!worldName.equals(
                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName()
        ) && !worldName.equals(
                GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()
        )) {
            return;
        }

        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;

        String path = "portal-anchors." + worldName;

        data.set(path + ".x", chunkX * 16.0 + 8.0);
        data.set(path + ".y", location.getY());
        data.set(path + ".z", chunkZ * 16.0 + 8.0);

        save();
    }

    public Location getPortalAnchor(World world) {
        if (data == null || world == null) return null;

        String path = "portal-anchors." + world.getName();

        if (!data.isConfigurationSection(path)) {
            return null;
        }

        return new Location(
                world,
                data.getDouble(path + ".x"),
                data.getDouble(path + ".y", 64.0),
                data.getDouble(path + ".z")
        );
    }


    public void savePortalBorderOriginals(
            Map<World, BorderManager.BorderState> originals
    ) {
        if (data == null) return;

        String root = "portal-border-originals";
        data.set(root, null);

        for (var entry : originals.entrySet()) {
            String path = root + "." + entry.getKey().getName();
            var state = entry.getValue();

            data.set(path + ".x", state.centerX());
            data.set(path + ".z", state.centerZ());
            data.set(path + ".size", state.size());
            data.set(path + ".warning-distance", state.warningDistance());
            data.set(path + ".damage-buffer", state.damageBuffer());
            data.set(path + ".damage-amount", state.damageAmount());
        }

        save();
    }

    public Map<World, BorderManager.BorderState>
    loadPortalBorderOriginals() {

        Map<World, BorderManager.BorderState> result =
                new HashMap<>();

        if (data == null) return result;

        ConfigurationSection section =
                data.getConfigurationSection("portal-border-originals");

        if (section == null) return result;

        for (String worldName : section.getKeys(false)) {
            World world = Bukkit.getWorld(worldName);
            if (world == null) continue;

            String path = "portal-border-originals." + worldName;

            double size = data.getDouble(path + ".size");

            if (!Double.isFinite(size) || size <= 0) continue;

            result.put(world,
                    new BorderManager.BorderState(
                            data.getDouble(path + ".x"),
                            data.getDouble(path + ".z"),
                            size,
                            data.getInt(path + ".warning-distance"),
                            data.getDouble(path + ".damage-buffer"),
                            data.getDouble(path + ".damage-amount")
                    )
            );
        }

        return result;
    }

}

