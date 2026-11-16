
package runi.myddns.challenges.games.levelblock.managers;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import runi.myddns.challenges.core.world.PortalStructure;
import runi.myddns.challenges.games.levelblock.LevelBlockGame;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.function.Predicate;
import java.util.logging.Level;

public final class PortalManager {

    private final LevelBlockGame game;
    private final File portalDir;
    private final Map<World, List<Location>> portalCache = new HashMap<>();

    public PortalManager(LevelBlockGame game) {
        this.game = game;
        this.portalDir = new File(
                game.getPlugin().getDataFolder(),
                "games/levelblock/portals"
        );

        if (!portalDir.exists() && !portalDir.mkdirs()) {
            game.getPlugin().getLogger().warning(
                    "LevelBlock portal directory could not be created."
            );
        }
    }

    private List<Location> portals(World world) {
        return portalCache.computeIfAbsent(world, this::loadWorld);
    }

    private List<Location> loadWorld(World world) {
        List<Location> result = new ArrayList<>();
        File file = new File(portalDir, world.getName() + ".yml");

        if (!file.exists()) return result;

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        for (String key : config.getKeys(false)) {
            result.add(new Location(
                    world,
                    config.getDouble(key + ".x"),
                    config.getDouble(key + ".y"),
                    config.getDouble(key + ".z")
            ));
        }

        return result;
    }

    public void registerPortal(Location location) {
        Location center = PortalStructure.findPortalCenter(location);
        if (center == null) return;

        World world = center.getWorld();
        if (world == null) return;

        List<Location> list = portals(world);
        boolean changed = removeInvalid(list);

        for (Location stored : list) {
            if (PortalStructure.isSamePortal(stored, center)) {
                if (changed) saveWorld(world);
                return;
            }
        }

        list.add(center.clone());
        saveWorld(world);
    }

    public Location getNearestPortal(
            Location target,
            Predicate<Location> allowed
    ) {
        if (target == null || target.getWorld() == null) return null;

        World world = target.getWorld();
        List<Location> list = portals(world);

        boolean changed = removeInvalid(list);

        Location nearest = null;
        double bestDistance = Double.MAX_VALUE;

        for (Location stored : list) {
            if (!allowed.test(stored)) continue;

            double distance = stored.distanceSquared(target);

            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = stored;
            }
        }

        if (changed) saveWorld(world);

        return nearest == null ? null : nearest.clone();
    }

    private boolean removeInvalid(List<Location> list) {
        return list.removeIf(location ->
                !PortalStructure.isActivePortal(location, true)
        );
    }

    public void removeInvalidPortalsNear(
            Location changedBlock,
            double radius
    ) {
        if (changedBlock == null || changedBlock.getWorld() == null) {
            return;
        }

        World world = changedBlock.getWorld();
        List<Location> list = portals(world);
        double maxDistance = radius * radius;

        boolean changed = list.removeIf(location ->
                location.distanceSquared(changedBlock) <= maxDistance
                        && !PortalStructure.isActivePortal(
                        location, false
                )
        );

        if (changed) saveWorld(world);
    }

    public Location findOrCreateNetherPortal(Location source) {
        World world = Bukkit.getWorld("world_levelblock_nether");
        if (world == null) return null;

        Location search = new Location(
                world,
                source.getX() / 8.0,
                source.getY(),
                source.getZ() / 8.0
        );

        Location existing = getNearestPortal(search, ignored -> true);
        if (existing != null) return existing;

        int x = search.getBlockX();
        int z = search.getBlockZ();

        world.getChunkAt(x >> 4, z >> 4);

        int y = findNetherY(world, x, z);

        return createPortal(world, x, y, z, true);
    }

    public Location findOrCreateOverworldPortal(Location source) {
        World world = Bukkit.getWorld("world_levelblock");
        if (world == null) return null;

        BorderManager border = game.getBorderManager();

        Location search = new Location(
                world,
                source.getX() * 8.0,
                source.getY(),
                source.getZ() * 8.0
        );

        Location existing = getNearestPortal(
                search,
                location -> border.isUnlocked(
                        world,
                        location.getBlockX(),
                        location.getBlockZ()
                )
        );

        if (existing != null) return existing;

        LevelBlockPos nearest = null;
        double bestDistance = Double.MAX_VALUE;

        for (LevelBlockPos pos : border.getUnlockedBlocks(world)) {
            // Das Portal benötigt zwei freigeschaltete Spalten.
            if (!border.isUnlocked(world, pos.x() + 1, pos.z())) {
                continue;
            }

            double dx = pos.x() - search.getX();
            double dz = pos.z() - search.getZ();
            double distance = dx * dx + dz * dz;

            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = pos;
            }
        }

        if (nearest == null) return null;

        int x = nearest.x();
        int z = nearest.z();

        world.getChunkAt(x >> 4, z >> 4);

        int y = world.getHighestBlockYAt(x, z) + 1;

        return createPortal(world, x, y, z, false);
    }

    private Location createPortal(
            World world, int x, int y, int z, boolean nether
    ) {
        y = Math.clamp(y, world.getMinHeight() + 2,
                world.getMaxHeight() - 6);

        // Platz für Rahmen und Ausgang schaffen.
        for (int dx = -1; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.getBlockAt(x + dx, y + dy, z + dz)
                            .setType(Material.AIR, false);
                }
            }
        }

        // Obsidianrahmen.
        for (int dx = -1; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                Material type = dx == -1 || dx == 2
                        || dy == 0 || dy == 4
                        ? Material.OBSIDIAN
                        : Material.NETHER_PORTAL;

                world.getBlockAt(x + dx, y + dy, z)
                        .setType(type, false);
            }
        }

        if (nether) {
            PortalStructure.createSafeNetherExit(
                    world, x, y, z
            );
        }

        Location center = new Location(
                world, x + 0.5, y + 2.0, z + 0.5
        );

        registerPortal(center);
        return center;
    }

    private int findNetherY(World world, int x, int z) {
        for (int y = 32; y <= 96; y++) {
            boolean clear = true;

            for (int dx = -1; dx <= 2 && clear; dx++) {
                for (int dy = 0; dy <= 4 && clear; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Material type = world.getBlockAt(
                                x + dx, y + dy, z + dz
                        ).getType();

                        if (!type.isAir() && type != Material.FIRE) {
                            clear = false;
                            break;
                        }
                    }
                }
            }

            if (clear) return y;
        }

        return 64;
    }

    private void saveWorld(World world) {
        YamlConfiguration config = new YamlConfiguration();

        for (Location location : portals(world)) {
            String key = location.getBlockX() + "_"
                    + location.getBlockY() + "_"
                    + location.getBlockZ();

            config.set(key + ".x", location.getX());
            config.set(key + ".y", location.getY());
            config.set(key + ".z", location.getZ());
        }

        try {
            config.save(new File(
                    portalDir, world.getName() + ".yml"
            ));
        } catch (IOException exception) {
            game.getPlugin().getLogger().log(
                    Level.SEVERE,
                    "LevelBlock portal data could not be saved.",
                    exception
            );
        }
    }

    public void clearPortalWorldData() {
        portalCache.clear();

        File[] files = portalDir.listFiles(
                (_, name) -> name.endsWith(".yml")
        );

        if (files == null) return;

        for (File file : files) {
            if (!file.delete()) {
                game.getPlugin().getLogger().warning(
                        "Could not delete portal file: " + file.getName()
                );
            }
        }
    }
}
