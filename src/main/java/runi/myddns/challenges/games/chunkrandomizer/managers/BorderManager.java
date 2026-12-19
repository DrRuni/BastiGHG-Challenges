package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import runi.myddns.challenges.core.world.GameWorldDefinition;

public class BorderManager {

    private World borderWorld;
    private World portalWorld;

    public boolean isActive() {
        return borderWorld != null;
    }

    // Vor der Wiederherstellung auch nach einem Absturz alte Grenzen aufheben.
    public void resetLoadedBorders() {
        resetWorld(GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD);
        resetWorld(GameWorldDefinition.CHUNK_RANDOMIZER_NETHER);
        borderWorld = null;
        portalWorld = null;
    }

    private void resetWorld(GameWorldDefinition definition) {
        World world = Bukkit.getWorld(definition.worldName());
        if (world != null) world.getWorldBorder().reset();
    }

    private boolean isChallengeWorld(World world) {
        return world != null && (
                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName()
                        .equalsIgnoreCase(world.getName())
                        || GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()
                        .equalsIgnoreCase(world.getName()));
    }

    public void createBorder(Player player) {
        if (player != null) createBorder(player.getLocation());
    }

    public void createBorder(Location location) {
        if (location == null || isActive() || !isChallengeWorld(location.getWorld())) return;
        borderWorld = location.getWorld();
        applyChunkBorder(location);
    }

    public boolean restoreBorder(World world, double centerX, double centerZ, double size) {
        if (isActive() || !isChallengeWorld(world)
                || !Double.isFinite(centerX) || !Double.isFinite(centerZ)
                || !Double.isFinite(size) || size <= 0) return false;

        applyBorder(world, centerX, centerZ, size);
        borderWorld = world;
        return true;
    }

    public void activatePortalBorder(Location arrival) {
        if (!isActive() || arrival == null) return;
        World world = arrival.getWorld();
        if (!isChallengeWorld(world) || world.equals(borderWorld)) return;

        // Während eines Kampfes gibt es höchstens eine zweite Welt.
        portalWorld = world;
        applyChunkBorder(arrival);
    }

    private void applyChunkBorder(Location location) {
        double x = (location.getBlockX() >> 4) * 16.0 + 8.0;
        double z = (location.getBlockZ() >> 4) * 16.0 + 8.0;
        applyBorder(location.getWorld(), x, z, 16.0);
    }

    private void applyBorder(World world, double x, double z, double size) {
        WorldBorder border = world.getWorldBorder();
        border.setCenter(x, z);
        border.setSize(size);
        border.setWarningDistance(0);
    }

    public void removeBorder() {
        if (portalWorld != null) {
            portalWorld.getWorldBorder().reset();
            portalWorld = null;
        }
        if (borderWorld != null) {
            borderWorld.getWorldBorder().reset();
            borderWorld = null;
        }
    }
}
