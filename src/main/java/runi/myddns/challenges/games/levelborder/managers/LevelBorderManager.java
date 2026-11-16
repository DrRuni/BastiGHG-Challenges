package runi.myddns.challenges.games.levelborder.managers;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import runi.myddns.challenges.games.levelborder.LevelBorderGame;
import runi.myddns.challenges.core.utils.ConsoleColor;

@SuppressWarnings("ClassCanBeRecord")
public class LevelBorderManager {

    private final LevelBorderGame game;
    private final BorderDataManager data;

    public LevelBorderManager(
            LevelBorderGame game,
            BorderDataManager data
    ) {
        this.game = game;
        this.data = data;

        new BukkitRunnable() {
            @Override
            public void run() {
                if (data.isActive()) applyBorder();
            }
        }.runTaskLater(game.getPlugin(), 20L);
    }

    public void applyBorder() {
        if (data.getCenter() == null) return;
        applyBorderToAllWorlds(data.getSize(), 0);
    }

    public void setCenter(Location loc) {
        loc.setX(Math.floor(loc.getX()) + 0.5);
        loc.setZ(Math.floor(loc.getZ()) + 0.5);

        data.setCenter(loc);

        if (loc.getWorld() != null) {
            loc.getWorld().setSpawnLocation(loc);
        }
    }

    public void setSize(double level) {
        double diameter = (level * 2) + 1;
        data.setSize(diameter);

        if (data.isActive()) {
            applyBorderToAllWorlds(diameter, 0);
        }
    }

    public void setActive(boolean active) {
        data.setActive(active);

        if (active) {
            if (data.getSize() <= 1.0) data.setSize(1.0);
            applyBorderToAllWorlds(data.getSize(), 0);
        } else {
            applyBorderToAllWorlds(1_000_000, 0);
        }
    }

    public void growByLevel(int diff) {
        double newSize = data.getSize() + (diff * 2);
        data.setSize(newSize);
        applyBorderToAllWorlds(newSize, 3);
    }

    public void resetBorder(Player initiator) {
        game.getPlugin().getLogger().info(
                ConsoleColor.RED + "     🔄 LevelBorder reset was executed by "
                        + (initiator != null ? initiator.getName() : "System")
                        + "."
                        + ConsoleColor.RESET
        );

        applyBorderToAllWorlds(1_000_000, 0);
        data.setCenter(null);
        data.setActive(false);
        data.resetAllPlayerLevels();
    }

    private void applyBorderToWorld(World world, double size, long transitionSeconds) {
        if (world == null || data.getCenter() == null) return;

        Location center = data.getCenter();
        WorldBorder border = world.getWorldBorder();

        double centerX = Math.floor(center.getX()) + 0.5;
        double centerZ = Math.floor(center.getZ()) + 0.5;

        if (border.getCenter().getX() != centerX
                || border.getCenter().getZ() != centerZ) {

            border.setCenter(centerX, centerZ);
        }

        border.changeSize(size, transitionSeconds * 20L);
    }


    private void applyBorderToAllWorlds(double size, long transitionSeconds) {
        Location center = data.getCenter();
        if (center == null || center.getWorld() == null) return;

        World overworld = center.getWorld();

        applyBorderToWorld(overworld, size, transitionSeconds);

        applyBorderToWorld(
                Bukkit.getWorld(overworld.getName() + "_nether"),
                size,
                transitionSeconds
        );

        World end = Bukkit.getWorld(overworld.getName() + "_the_end");

        if (end != null) {
            end.getWorldBorder().setSize(59_999_968);
        }
    }


    public double getRadius() {
        return data.getSize() / 2.0;
    }

    public Location getCenterForWorld(World world) {
        Location center = data.getCenter();
        if (center == null || world == null) return null;

        return new Location(
                world,
                Math.floor(center.getX()) + 0.5,
                center.getY(),
                Math.floor(center.getZ()) + 0.5
        );
    }

    public boolean isInsideBorder(Location loc) {
        if (loc == null || loc.getWorld() == null) return false;
        if (!data.isActive()) return false;

        Location center = getCenterForWorld(loc.getWorld());
        if (center == null) return false;

        double radius = getRadius();
        double dx = Math.abs(loc.getX() - center.getX());
        double dz = Math.abs(loc.getZ() - center.getZ());

        return dx <= radius && dz <= radius;
    }

    @SuppressWarnings("unused")
    public boolean isOutsideBorder(Location loc) {
        return !isInsideBorder(loc);
    }

    public BorderDataManager getData() {
        return data;
    }

    public LevelBorderGame getGame() {
        return game;
    }
}