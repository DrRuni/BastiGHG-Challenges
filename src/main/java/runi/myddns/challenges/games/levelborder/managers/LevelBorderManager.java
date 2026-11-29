package runi.myddns.challenges.games.levelborder.managers;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import runi.myddns.challenges.core.world.GameWorldDefinition;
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
        applyBorderToAllWorlds(data.getSize(), 0);
    }



    public void setCenter(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return;
        }

        if (!game.isLevelBorderWorld(loc.getWorld())) {
            return;
        }

        loc = loc.clone();
        loc.setX(Math.floor(loc.getX()) + 0.5);
        loc.setZ(Math.floor(loc.getZ()) + 0.5);

        data.setCenter(loc);

        if (loc.getWorld().getEnvironment()
                == World.Environment.NORMAL) {
            loc.getWorld().setSpawnLocation(loc);
        }

        if (data.isActive()) {
            applyBorderToWorld(
                    loc.getWorld(),
                    data.getSize(),
                    0
            );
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

        data.clearDimensionCenters();
        data.setActive(false);
        data.resetAllPlayerLevels();
    }


    private void applyBorderToWorld(
            World world,
            double size,
            long transitionSeconds
    ) {
        if (world == null) return;

        WorldBorder border = world.getWorldBorder();
        Location center = data.getDimensionCenter(world);

        if (center == null) {
            border.setSize(59_999_968);
            return;
        }

        double x = Math.floor(center.getX()) + 0.5;
        double z = Math.floor(center.getZ()) + 0.5;

        border.setCenter(x, z);
        border.changeSize(size, transitionSeconds * 20L);
    }


    private void applyBorderToAllWorlds(
            double size,
            long transitionSeconds
    ) {
        applyBorderToWorld(
                Bukkit.getWorld(
                        GameWorldDefinition.LEVEL_BORDER_OVERWORLD.worldName()
                ),
                size,
                transitionSeconds
        );

        applyBorderToWorld(
                Bukkit.getWorld(
                        GameWorldDefinition.LEVEL_BORDER_NETHER.worldName()
                ),
                size,
                transitionSeconds
        );

        applyBorderToWorld(
                Bukkit.getWorld(
                        GameWorldDefinition.LEVEL_BORDER_END.worldName()
                ),
                size,
                transitionSeconds
        );
    }


    public void initializeDimensionBorder(Location location) {
        if (!data.isActive()) return;

        if (data.initializeDimensionCenter(location)) {
            applyBorderToWorld(
                    location.getWorld(),
                    data.getSize(),
                    0
            );
        }
    }


    public double getRadius() {
        return data.getSize() / 2.0;
    }

    public Location getCenterForWorld(World world) {
        return data.getDimensionCenter(world);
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