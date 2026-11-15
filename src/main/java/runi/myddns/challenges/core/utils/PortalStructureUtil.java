package runi.myddns.challenges.core.utils;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PortalStructureUtil {

    private static final int MAX_PORTAL_BLOCKS = 512;

    private PortalStructureUtil() {
    }

    public static Location findPortalCenter(Location start) {
        if (start == null || start.getWorld() == null) return null;

        World world = start.getWorld();
        Block seed = null;
        double bestDistance = Double.MAX_VALUE;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int y = start.getBlockY() + dy;

                if (y < world.getMinHeight()
                        || y >= world.getMaxHeight()) continue;

                for (int dz = -4; dz <= 4; dz++) {
                    int x = start.getBlockX() + dx;
                    int z = start.getBlockZ() + dz;

                    if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;

                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType() != Material.NETHER_PORTAL) continue;

                    double distance = dx * dx + dy * dy + dz * dz;

                    if (distance < bestDistance) {
                        bestDistance = distance;
                        seed = block;
                    }
                }
            }
        }

        if (seed == null) return null;

        List<Block> connected = collectConnected(seed);
        if (connected.isEmpty()) return null;

        double cx = 0;
        double cy = 0;
        double cz = 0;

        for (Block block : connected) {
            cx += block.getX();
            cy += block.getY();
            cz += block.getZ();
        }

        cx /= connected.size();
        cy /= connected.size();
        cz /= connected.size();

        Block centerBlock = null;
        double nearest = Double.MAX_VALUE;

        for (Block block : connected) {
            double dx = block.getX() - cx;
            double dy = block.getY() - cy;
            double dz = block.getZ() - cz;

            double distance = dx * dx + dy * dy + dz * dz;

            if (distance < nearest) {
                nearest = distance;
                centerBlock = block;
            }
        }

        return centerBlock == null
                ? null
                : centerBlock.getLocation().add(0.5, 0, 0.5);
    }

    public static boolean isActivePortal(Location location, boolean loadChunk) {
        if (location == null || location.getWorld() == null) return false;

        World world = location.getWorld();
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return false;
        }

        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            if (!loadChunk) return true;
            world.getChunkAt(x >> 4, z >> 4);
        }

        return world.getBlockAt(x, y, z).getType() == Material.NETHER_PORTAL;
    }

    public static boolean isSamePortal(Location first, Location second) {
        if (first == null || second == null) return false;
        if (first.getWorld() == null || first.getWorld() != second.getWorld()) {
            return false;
        }

        if (!isActivePortal(first, true)
                || !isActivePortal(second, true)) {
            return false;
        }

        Block target = second.getBlock();

        for (Block block : collectConnected(first.getBlock())) {
            if (block.equals(target)) return true;
        }

        return false;
    }

    private static List<Block> collectConnected(Block start) {
        List<Block> result = new ArrayList<>();

        if (start.getType() != Material.NETHER_PORTAL) {
            return result;
        }

        ArrayDeque<Block> queue = new ArrayDeque<>();
        Set<Block> visited = new HashSet<>();

        queue.add(start);
        visited.add(start);

        int[][] directions = {
                {1, 0, 0}, {-1, 0, 0},
                {0, 1, 0}, {0, -1, 0},
                {0, 0, 1}, {0, 0, -1}
        };

        while (!queue.isEmpty() && result.size() < MAX_PORTAL_BLOCKS) {
            Block current = queue.removeFirst();
            result.add(current);

            for (int[] direction : directions) {
                int x = current.getX() + direction[0];
                int y = current.getY() + direction[1];
                int z = current.getZ() + direction[2];

                World world = current.getWorld();

                if (y < world.getMinHeight()
                        || y >= world.getMaxHeight()) continue;

                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;

                Block next = world.getBlockAt(x, y, z);

                if (next.getType() == Material.NETHER_PORTAL
                        && visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }

        return result;
    }

    public static void createSafeNetherExit(
            World world, int x, int y, int z
    ) {

        for (int dx = 0; dx <= 1; dx++) {
            for (int dz : new int[]{-1, 1}) {

                world.getBlockAt(x + dx, y, z + dz)
                        .setType(Material.OBSIDIAN, false);

                for (int dy = 1; dy <= 2; dy++) {
                    world.getBlockAt(x + dx, y + dy, z + dz)
                            .setType(Material.AIR, false);
                }
            }
        }
    }
}
