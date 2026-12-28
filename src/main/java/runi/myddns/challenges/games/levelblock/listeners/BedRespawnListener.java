package runi.myddns.challenges.games.levelblock.listeners;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import runi.myddns.challenges.games.levelblock.LevelBlockGame;

/** Gemeinsame Berechnung der sicheren Position auf dem Kopfteil eines Bettes. */
public final class BedRespawnListener {

    private BedRespawnListener() {
    }

    public static Location topOfBed(LevelBlockGame game, Block block, Location facing) {
        if (block == null || facing == null || !(block.getBlockData() instanceof Bed bed)) {
            return null;
        }

        Block head = bed.getPart() == Bed.Part.HEAD
                ? block
                : block.getRelative(bed.getFacing());

        if (!(head.getBlockData() instanceof Bed headData)
                || headData.getPart() != Bed.Part.HEAD) {
            return null;
        }

        // LevelBlock verwendet freigeschaltete X/Z-Spalten als Border.
        if (!game.getBorderManager().isInside(head.getLocation())) {
            return null;
        }

        if (!head.getRelative(0, 1, 0).isPassable()
                || !head.getRelative(0, 2, 0).isPassable()) {
            return null;
        }

        return new Location(
                head.getWorld(),
                head.getX() + 0.5,
                head.getY() + 9.0 / 16.0 + 0.001,
                head.getZ() + 0.5,
                facing.getYaw(),
                facing.getPitch()
        );
    }

    public static Location nearBedSpawn(LevelBlockGame game, Location spawn, Location facing) {
        if (spawn == null || spawn.getWorld() == null) return null;

        // Zuerst den exakten gespeicherten Bettblock prüfen.
        Block origin = spawn.getBlock();
        Location direct = topOfBed(game, origin, facing);
        if (direct != null) return direct;

        // Nur als Fallback für Bukkit-Spawns, die eine Nachbarposition liefern.
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Location candidate = topOfBed(
                            game, origin.getRelative(dx, dy, dz), facing);
                    if (candidate != null) return candidate;
                }
            }
        }
        return null;
    }
}

