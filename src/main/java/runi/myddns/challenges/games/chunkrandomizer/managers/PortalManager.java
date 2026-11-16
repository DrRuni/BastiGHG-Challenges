package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import runi.myddns.challenges.core.world.PortalStructure;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PortalManager {

    private final JavaPlugin plugin;
    private final File portalDir;
    private final Map<World, List<Location>> portalCache = new HashMap<>();

    public PortalManager(ChunkRandomizerGame game) {
        this.plugin = game.getPlugin();
        this.portalDir = new File(plugin.getDataFolder(), "games/chunkrandomizer/portals");

        if (!portalDir.exists() && !portalDir.mkdirs()) {
            plugin.getLogger().warning(
                    "Portal directory could not be created."
            );
        }
    }

    public void loadAllPortals() {
        for (World world : Bukkit.getWorlds()) {
            loadWorldPortals(world);
        }
    }

    private void loadWorldPortals(World world) {

        File file = new File(portalDir, world.getName() + ".yml");
        List<Location> list = new ArrayList<>();

        if (file.exists()) {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            for (String key : cfg.getKeys(false)) {
                list.add(new Location(
                        world,
                        cfg.getDouble(key + ".x"),
                        cfg.getDouble(key + ".y"),
                        cfg.getDouble(key + ".z")
                ));
            }
        }
        portalCache.put(world, list);
    }

    private List<Location> loadPortals(World world) {
        File file = new File(portalDir, world.getName() + ".yml");
        List<Location> result = new ArrayList<>();
        if (!file.exists()) return result;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (String key : cfg.getKeys(false)) {
            result.add(new Location(world, cfg.getDouble(key + ".x"),
                    cfg.getDouble(key + ".y"), cfg.getDouble(key + ".z")));
        }
        return result;
    }

    public Location getNearestPortal(Location target) {

        if (target == null || target.getWorld() == null) return null;

        World world = target.getWorld();
        List<Location> portals = portalCache.computeIfAbsent(world, ignored -> loadPortals(world));

        if (portals.isEmpty()) return null;

        Location nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        boolean changed = false;

        Iterator<Location> iterator = portals.iterator();

        while (iterator.hasNext()) {
            Location stored = iterator.next();

            if (!isActivePortal(stored, true)) {
                iterator.remove();
                changed = true;
                continue;
            }

            double distance = stored.distanceSquared(target);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = stored;
            }
        }

        if (changed) saveWorldPortals(world);

        return nearest != null ? nearest.clone() : null;
    }

    public void registerPortal(Location center) {

        if (center == null || center.getWorld() == null) return;

        Location actual = PortalStructure.findPortalCenter(center);
        if (actual == null) return;

        World world = actual.getWorld();

        List<Location> portals = portalCache.computeIfAbsent(world, this::loadPortals);

        boolean changed = false;

        Iterator<Location> iterator = portals.iterator();

        while (iterator.hasNext()) {
            Location stored = iterator.next();

            if (!isActivePortal(stored, true)) {
                iterator.remove();
                changed = true;
                continue;
            }

            if (PortalStructure.isSamePortal(stored, actual)) {
                if (changed) saveWorldPortals(world);
                return;
            }
        }

        portals.add(actual.clone());
        saveWorldPortals(world);
    }

    private boolean isActivePortal(Location center, boolean loadChunk) {
        return PortalStructure.isActivePortal(center, loadChunk);
    }

    public void removeInvalidPortalsNear(Location changedBlock, double radius) {

        if (changedBlock == null || changedBlock.getWorld() == null) return;

        World world = changedBlock.getWorld();
        List<Location> portals = portalCache.computeIfAbsent(world, ignored -> loadPortals(world));

        if (portals == null || portals.isEmpty()) return;

        boolean changed = false;
        double squaredRadius = radius * radius;

        Iterator<Location> iterator = portals.iterator();

        while (iterator.hasNext()) {

            Location stored = iterator.next();

            if (stored.distanceSquared(changedBlock) > squaredRadius) continue;

            if (!isActivePortal(stored, false)) {
                iterator.remove();
                changed = true;
            }
        }

        if (changed) saveWorldPortals(world);
    }

    public Location findPortalCenter(Location start) {
        return PortalStructure.findPortalCenter(start);
    }

    public Location createOverworldPortal(World overworld, Location fromNether) {

        int x = fromNether.getBlockX() * 8;
        int z = fromNether.getBlockZ() * 8;

        Chunk c = overworld.getChunkAt(x >> 4, z >> 4);
        if (!c.isLoaded()) c.load();

        int y = overworld.getHighestBlockYAt(x, z) + 1;

        clearArea(overworld, x, y, z);
        buildPortal(overworld, x, y, z);

        Location center = new Location(overworld, x + 0.5, y + 1, z + 0.5);
        registerPortal(center);
        return center;
    }

    public Location createNetherPortal(World nether, Location fromOverworld) {

        int x = Math.floorDiv(fromOverworld.getBlockX(), 8);
        int z = Math.floorDiv(fromOverworld.getBlockZ(), 8);

        Chunk c = nether.getChunkAt(x >> 4, z >> 4);
        if (!c.isLoaded()) c.load();

        int y = findSafeNetherY(nether, x, z);

        clearArea(nether, x, y, z);
        buildPortal(nether, x, y, z);
        PortalStructure.createSafeNetherExit(nether, x, y, z);

        Location center = new Location(nether, x + 0.5, y + 1, z + 0.5);
        registerPortal(center);
        return center;
    }





    private void buildPortal(World w, int x, int y, int z) {
        for (int dx = -1; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                Block b = w.getBlockAt(x + dx, y + dy, z);

                if (dx == -1 || dx == 2 || dy == 0 || dy == 4) {
                    b.setType(Material.OBSIDIAN, false);
                } else {
                    b.setType(Material.AIR, false);
                }
            }
        }

        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                w.getBlockAt(x + dx, y + dy, z).setType(Material.NETHER_PORTAL, false);
            }
        }
    }

    private void clearArea(World w, int x, int y, int z) {
        for (int dx = -1; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    w.getBlockAt(x + dx, y + dy, z + dz).setType(Material.AIR);
                }
            }
        }
    }

    private int findSafeNetherY(World nether, int x, int z) {
        Chunk c = nether.getChunkAt(x >> 4, z >> 4);
        if (!c.isLoaded()) c.load();

        for (int y = 32; y <= 96; y++) {
            boolean areaClear = true;

            for (int dx = -1; dx <= 2; dx++) {
                for (int dy = 0; dy <= 4; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Material type = nether.getBlockAt(x + dx, y + dy, z + dz).getType();

                        if (!type.isAir() && type != Material.FIRE) {
                            areaClear = false;
                            break;
                        }
                    }
                    if (!areaClear) break;
                }
                if (!areaClear) break;
            }

            if (!areaClear) continue;

            boolean hasGround = true;

            for (int dx = -1; dx <= 2; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Material ground = nether.getBlockAt(x + dx, y - 1, z + dz).getType();

                    if (ground == Material.LAVA || ground.isAir()) {
                        hasGround = false;
                        break;
                    }
                }

                if (!hasGround) break;
            }

            if (hasGround) {
                return y;
            }
        }

        return 64;
    }

    private void saveWorldPortals(World world) {

        File file = new File(portalDir, world.getName() + ".yml");
        YamlConfiguration cfg = new YamlConfiguration();

        List<Location> list = portalCache.get(world);
        if (list != null) {
            for (Location l : list) {
                String key = UUID.randomUUID().toString();
                cfg.set(key + ".x", l.getX());
                cfg.set(key + ".y", l.getY());
                cfg.set(key + ".z", l.getZ());
            }
        }

        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(
                    java.util.logging.Level.SEVERE,
                    "Failed to save portal data for world " + world.getName() + ".",
                    e
            );
        }
    }

    public void clearPortalWorldData() {

        portalCache.clear();

        if (portalDir.exists()) {
            File[] files = portalDir.listFiles(
                    (_, name) -> name.endsWith(".yml")
            );
            if (files != null) {
                for (File file : files) {
                    if (!file.delete()) {
                        plugin.getLogger().warning(
                                "Portal file could not be deleted: " + file.getName()
                        );
                    }
                }
            }
        }
    }
}