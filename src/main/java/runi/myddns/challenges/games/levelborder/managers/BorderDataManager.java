package runi.myddns.challenges.games.levelborder.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import runi.myddns.challenges.core.respawn.RespawnManager;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.levelborder.LevelBorderGame;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class BorderDataManager {

    private final LevelBorderGame game;
    private final File dataFile;
    private final YamlConfiguration dataCfg;

    public BorderDataManager(LevelBorderGame game) {
        this.game = game;

        File gameFolder = new File(
                game.getPlugin().getDataFolder(),
                "games/levelborder"
        );

        if (!gameFolder.exists() && !gameFolder.mkdirs()) {
            game.getPlugin().getLogger().severe("LevelBorder folder could not be created: " + gameFolder.getAbsolutePath());
        }

        dataFile = new File(
                gameFolder,
                "gamedata.yml"
        );

        LevelBorderDataMigration.migrate(
                dataFile,
                game.getPlugin(),
                game.getPlugin().getLogger()
        );

        dataCfg = new YamlConfiguration();
        dataCfg.options().parseComments(true);

        try {
            dataCfg.load(dataFile);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            throw new IllegalStateException("LevelBorder gamedata.yml could not be loaded.", e);
        }
    }

    public Location getCenter() {
        World world = Bukkit.getWorld(
                GameWorldDefinition.LEVEL_BORDER_OVERWORLD.worldName()
        );

        return getDimensionCenter(world);
    }



    public Location getDimensionCenter(World world) {
        if (world == null) return null;

        String path = "border.centers." + world.getName();

        if (!dataCfg.isConfigurationSection(path)) {
            return null;
        }

        return new Location(
                world,
                dataCfg.getDouble(path + ".x"),
                dataCfg.getDouble(path + ".y"),
                dataCfg.getDouble(path + ".z")
        );
    }

    public boolean initializeDimensionCenter(Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }

        World world = location.getWorld();

        // Bereits initialisiert: Mittelpunkt nicht verschieben.
        if (getDimensionCenter(world) != null) {
            return false;
        }

        Location centered = location.clone();
        centered.setX(Math.floor(location.getX()) + 0.5);
        centered.setZ(Math.floor(location.getZ()) + 0.5);

        String path = "border.centers." + world.getName();

        dataCfg.set(path + ".x", centered.getX());
        dataCfg.set(path + ".y", centered.getY());
        dataCfg.set(path + ".z", centered.getZ());

        save();
        return true;
    }

    public void clearDimensionCenters() {
        dataCfg.set("border.centers", null);
        dataCfg.set("border.center", null);
        dataCfg.set("border.world", null);
        save();
    }

    public void setCenter(Location center) {
        if (center == null || center.getWorld() == null) {
            return;
        }

        World world = center.getWorld();

        Location old = getDimensionCenter(world);

        boolean moved = old == null
                || old.getBlockX() != center.getBlockX()
                || old.getBlockZ() != center.getBlockZ();

        String path = "border.centers." + world.getName();

        dataCfg.set(path + ".x", center.getX());
        dataCfg.set(path + ".y", center.getY());
        dataCfg.set(path + ".z", center.getZ());

        saveBorderChange(isActive() && moved);
    }

    public String getRespawnRevision() {

        return dataCfg.getString(
                "border.respawn-revision"
        );
    }

    private void saveBorderChange(boolean invalidate) {

        if (invalidate) {

            dataCfg.set(
                    "border.respawn-revision",
                    java.util.UUID.randomUUID().toString()
            );
        }

        save();

        if (invalidate) {

            RespawnManager.invalidateSpawns(
                    game.getId()
            );
        }
    }

    public double getSize() {
        return dataCfg.getDouble(
                "border.size",
                50.0
        );
    }

    public void setSize(double size) {
        dataCfg.set(
                "border.size",
                size
        );

        save();
    }

    public boolean isActive() {
        return dataCfg.getBoolean(
                "border.active",
                false
        );
    }

    public void setActive(boolean active) {

        boolean started = active && !isActive();

        dataCfg.set(
                "border.active",
                active
        );

        saveBorderChange(started);
    }

    public int getMaxTotalLevel() {
        return dataCfg.getInt(
                "border.max-total-level",
                0
        );
    }

    public void setMaxTotalLevel(int level) {
        dataCfg.set(
                "border.max-total-level",
                level
        );

        save();
    }

    public void savePlayerLevel(Player player) {

        String path =
                "players."
                        + player.getName();

        dataCfg.set(
                path + ".uuid",
                player.getUniqueId().toString()
        );

        dataCfg.set(
                path + ".level",
                player.getLevel()
        );

        save();
    }

    public Map<String, Integer> getAllPlayerLevels() {

        Map<String, Integer> map =
                new LinkedHashMap<>();

        ConfigurationSection players = dataCfg.getConfigurationSection("players");

        if (players != null) {
            for (String name : players.getKeys(false)) {

                map.put(
                        name,
                        dataCfg.getInt(
                                "players."
                                        + name
                                        + ".level",
                                0
                        )
                );
            }
        }

        return map;
    }

    public void registerPlayer(Player player) {
        String path = "players." + player.getName();
        if (dataCfg.isConfigurationSection(path)) return;

        dataCfg.set(path + ".uuid", player.getUniqueId().toString());
        dataCfg.set(path + ".level", player.getLevel());
        save();
    }

    public boolean isScoreboardVisible(Player player) {
        return dataCfg.getBoolean("players." + player.getName() + ".scoreboard-visible", false);
    }

    public void setScoreboardVisible(Player player, boolean visible) {
        registerPlayer(player);
        dataCfg.set("players." + player.getName() + ".scoreboard-visible", visible);
        save();
    }

    public long getTimerSeconds() {
        return dataCfg.getLong(
                "timer.seconds",
                0
        );
    }

    public void setTimer(long seconds) {
        dataCfg.set(
                "timer.seconds",
                seconds
        );

        save();
    }

    public int getTotalLevelSum() {

        int total = 0;

        ConfigurationSection players = dataCfg.getConfigurationSection("players");

        if (players != null) {
            for (String name : players.getKeys(false)) {

                total += dataCfg.getInt(
                        "players."
                                + name
                                + ".level",
                        0
                );
            }
        }

        return total;
    }

    public void resetAllPlayerLevels() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isLevelBorderPlayer(player)) continue;

            player.setLevel(0);
            player.setExp(0.0f);
            player.setTotalExperience(0);
        }
    }

    public void reload() {
        try {
            dataCfg.load(dataFile);
        } catch (IOException |
                 org.bukkit.configuration.InvalidConfigurationException e) {
            throw new IllegalStateException("LevelBorder gamedata.yml could not be reloaded.", e);
        }
    }

    private void save() {
        String marker = "__LEVELBORDER_EMPTY__";

        String[] worlds = {
                "world_levelborder",
                "world_levelborder_nether",
                "world_levelborder_the_end"
        };

        try {
            for (String world : worlds) {
                String path = "border.centers." + world;

                if (!dataCfg.isConfigurationSection(path)) {
                    dataCfg.set(path, marker);
                }
            }

            String yaml = dataCfg.saveToString()
                    .replace(": " + marker, ":");

            java.nio.file.Files.writeString(
                    dataFile.toPath(),
                    yaml,
                    java.nio.charset.StandardCharsets.UTF_8
            );

        } catch (IOException exception) {
            game.getPlugin().getLogger().warning(
                    "Failed to save LevelBorder gamedata.yml"
            );
        } finally {
            for (String world : worlds) {
                String path = "border.centers." + world;

                if (marker.equals(dataCfg.getString(path))) {
                    dataCfg.set(path, null);
                }
            }
        }
    }
}