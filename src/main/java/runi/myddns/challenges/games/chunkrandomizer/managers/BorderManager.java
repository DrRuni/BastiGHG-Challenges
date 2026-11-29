
package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class BorderManager {

    public record BorderState(
            double centerX,
            double centerZ,
            double size,
            int warningDistance,
            double damageBuffer,
            double damageAmount
    ) {}

    private World borderWorld;
    private Location originalCenter;
    private double originalSize;
    private int originalWarningDistance;
    private double originalDamageBuffer;
    private double originalDamageAmount;
    private final Map<World, BorderState> portalBorderOriginals =
            new HashMap<>();

    private boolean active = false;

    public void createBorder(Player player) {
        if (player == null) return;

        createBorder(player.getLocation());
    }

    public void createBorder(Location location) {
        if (location == null || location.getWorld() == null || active) {
            return;
        }

        World world = location.getWorld();

        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;

        double centerX = chunkX * 16.0 + 8.0;
        double centerZ = chunkZ * 16.0 + 8.0;

        WorldBorder border = world.getWorldBorder();

        borderWorld = world;
        originalCenter = border.getCenter().clone();
        originalSize = border.getSize();
        originalWarningDistance = border.getWarningDistance();
        originalDamageBuffer = border.getDamageBuffer();
        originalDamageAmount = border.getDamageAmount();

        border.setCenter(centerX, centerZ);
        border.setSize(16.0);
        border.setWarningDistance(0);

        active = true;
        borderChangeListener.accept(location);
    }

    public boolean restoreBorder(
            World world,
            double centerX,
            double centerZ,
            double size
    ) {

        if (world == null || active) {
            return false;
        }

        if (!Double.isFinite(centerX)
                || !Double.isFinite(centerZ)
                || !Double.isFinite(size)
                || size <= 0) {
            return false;
        }

        WorldBorder border = world.getWorldBorder();

        borderWorld = world;
        originalCenter = border.getCenter().clone();
        originalSize = border.getSize();
        originalWarningDistance = border.getWarningDistance();
        originalDamageBuffer = border.getDamageBuffer();
        originalDamageAmount = border.getDamageAmount();

        border.setCenter(centerX, centerZ);
        border.setSize(size);
        border.setWarningDistance(0);

        active = true;

        return true;
    }


    public void removeBorder() {

        if (!active || borderWorld == null) return;

        WorldBorder border = borderWorld.getWorldBorder();

        if (originalCenter != null) {
            border.setCenter(originalCenter);
        }

        border.setSize(originalSize);
        border.setWarningDistance(originalWarningDistance);
        border.setDamageBuffer(originalDamageBuffer);
        border.setDamageAmount(originalDamageAmount);

        borderWorld = null;
        originalCenter = null;
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    public void setOriginalBorderState(BorderState state) {

        if (state == null || borderWorld == null || !active) {
            return;
        }

        originalCenter = new Location(
                borderWorld,
                state.centerX(),
                0,
                state.centerZ()
        );

        originalSize = state.size();
        originalWarningDistance = state.warningDistance();
        originalDamageBuffer = state.damageBuffer();
        originalDamageAmount = state.damageAmount();
    }

    public BorderState getOriginalBorderState() {

        if (originalCenter == null) return null;

        return new BorderState(
                originalCenter.getX(),
                originalCenter.getZ(),
                originalSize,
                originalWarningDistance,
                originalDamageBuffer,
                originalDamageAmount
        );
    }

    private Consumer<Location> borderChangeListener = _ -> {};

    public void setBorderChangeListener(Consumer<Location> listener) {
        borderChangeListener = listener != null ? listener : _ -> {};
    }

    public void activatePortalBorder(Location anchor) {
        if (anchor == null || anchor.getWorld() == null) {
            return;
        }

        if (!active) {
            return;
        }

        World world = anchor.getWorld();

        if (active && world.equals(borderWorld)) {
            return;
        }

        WorldBorder border = world.getWorldBorder();

        portalBorderOriginals.computeIfAbsent(world, _ ->
                new BorderState(
                        border.getCenter().getX(),
                        border.getCenter().getZ(),
                        border.getSize(),
                        border.getWarningDistance(),
                        border.getDamageBuffer(),
                        border.getDamageAmount()
                )
        );

        int chunkX = anchor.getBlockX() >> 4;
        int chunkZ = anchor.getBlockZ() >> 4;

        border.setCenter(
                chunkX * 16.0 + 8.0,
                chunkZ * 16.0 + 8.0
        );

        border.setSize(16.0);
        border.setWarningDistance(0);
    }


    public void removePortalBorders() {

        for (Map.Entry<World, BorderState> entry
                : portalBorderOriginals.entrySet()) {

            World world = entry.getKey();
            BorderState original = entry.getValue();

            if (world == null || original == null) {
                continue;
            }

            WorldBorder border = world.getWorldBorder();

            border.setCenter(
                    original.centerX(),
                    original.centerZ()
            );

            border.setSize(original.size());
            border.setWarningDistance(
                    original.warningDistance()
            );
            border.setDamageBuffer(
                    original.damageBuffer()
            );
            border.setDamageAmount(
                    original.damageAmount()
            );
        }

        portalBorderOriginals.clear();
    }


    public Map<World, BorderState> getPortalBorderOriginals() {
        return Map.copyOf(portalBorderOriginals);
    }

    public void restorePortalBorderOriginals(
            Map<World, BorderState> originals
    ) {
        portalBorderOriginals.clear();

        if (originals != null) {
            portalBorderOriginals.putAll(originals);
        }
    }

}

