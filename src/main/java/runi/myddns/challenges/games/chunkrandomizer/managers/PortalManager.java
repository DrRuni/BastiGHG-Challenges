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

        if (portals.isEmpty()) return;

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


    public Location getPortalInChunk(Location anchor) {

        if (anchor == null || anchor.getWorld() == null) {
            return null;
        }

        World world = anchor.getWorld();

        List<Location> portals = portalCache.computeIfAbsent(
                world, this::loadPortals
        );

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

            if (!isPortalInsideChunk(stored, anchor)) {
                continue;
            }

            double distance = stored.distanceSquared(anchor);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = stored;
            }
        }

        if (changed) {
            saveWorldPortals(world);
        }

        return nearest != null ? nearest.clone() : null;
    }


    public Location createPortalInChunk(Location anchor) {

        if (anchor == null || anchor.getWorld() == null) {
            return null;
        }

        World world = anchor.getWorld();

        // Mittelpunkt des gespeicherten Chunks.
        int chunkX = anchor.getBlockX() >> 4;
        int chunkZ = anchor.getBlockZ() >> 4;

        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;

        world.getChunkAt(chunkX, chunkZ).load();

        int y;

        if (world.getEnvironment() == World.Environment.NETHER) {
            y = findSafeNetherY(world, x, z);
        } else {
            y = world.getHighestBlockYAt(x, z) + 1;
        }

        y = Math.clamp(
                y,
                world.getMinHeight() + 2,
                world.getMaxHeight() - 6
        );

        clearArea(world, x, y, z);
        buildPortal(world, x, y, z);

        if (world.getEnvironment() == World.Environment.NETHER) {
            PortalStructure.createSafeNetherExit(world, x, y, z);
        }

        Location center = new Location(
                world,
                x + 0.5,
                y + 1.0,
                z + 0.5
        );

        registerPortal(center);

        return center;
    }

    private boolean isPortalInsideChunk(
            Location portal,
            Location anchor
    ) {
        if (portal == null || anchor == null
                || portal.getWorld() == null
                || portal.getWorld() != anchor.getWorld()) {
            return false;
        }

        int minX = (anchor.getBlockX() >> 4) * 16;
        int minZ = (anchor.getBlockZ() >> 4) * 16;

        int maxX = minX + 15;
        int maxZ = minZ + 15;

        // Konservativer Sicherheitsabstand für einen
        // normalen Netherportalrahmen.
        int margin = 3;

        int x = portal.getBlockX();
        int z = portal.getBlockZ();

        return x >= minX + margin
                && x <= maxX - margin
                && z >= minZ + margin
                && z <= maxZ - margin;
    }

}