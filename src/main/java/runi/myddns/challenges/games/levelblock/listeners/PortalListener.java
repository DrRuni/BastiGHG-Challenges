
package runi.myddns.challenges.games.levelblock.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import runi.myddns.challenges.core.world.GamePortalWorldResolver;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.core.world.PortalStructure;
import runi.myddns.challenges.games.levelblock.LevelBlockGame;
import runi.myddns.challenges.games.levelblock.managers.BorderManager;
import runi.myddns.challenges.games.levelblock.managers.PortalManager;

public final class PortalListener implements Listener {

    private final LevelBlockGame game;
    private final PortalManager portalManager;

    public PortalListener(
            LevelBlockGame game,
            PortalManager portalManager
    ) {
        this.game = game;
        this.portalManager = portalManager;
    }

    @EventHandler(
            priority = EventPriority.HIGH,
            ignoreCancelled = true
    )
    public void onPortal(PlayerPortalEvent event) {

        Player player = event.getPlayer();

        if (!game.isLevelBlockPlayer(player)) return;

        if (event.getCause()
                == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {

            handleNetherPortal(event);
            return;
        }

        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> {
                    if (!player.isOnline()
                            || !game.isLevelBlockPlayer(player)) {
                        return;
                    }

                    initializeDestination(player);

                    BorderManager border = game.getBorderManager();

                    border.getDisplayManager().refreshAll();
                    border.getLineManager().refreshAll();

                    if (player.getWorld().getName().equalsIgnoreCase(
                            GameWorldDefinition.LEVEL_BLOCK_OVERWORLD
                                    .worldName()
                    )) {
                        faceUnlockedExit(player);
                    }
                },
                2L
        );
    }

    private void handleNetherPortal(PlayerPortalEvent event) {

        World source = event.getFrom().getWorld();
        if (source == null) return;

        GameWorldDefinition destination =
                GamePortalWorldResolver.resolve(
                        source,
                        PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                );

        if (destination == null) {
            event.setCancelled(true);
            return;
        }

        Location sourcePortal =
                PortalStructure.findPortalCenter(event.getFrom());

        if (sourcePortal == null) {
            event.setCancelled(true);
            return;
        }

        portalManager.registerPortal(sourcePortal);

        Location target;

        if (source.getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        )) {
            target = portalManager.findOrCreateNetherPortal(
                    sourcePortal
            );

        } else if (source.getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName()
        )) {
            target = portalManager.findOrCreateOverworldPortal(
                    sourcePortal
            );

        } else {
            event.setCancelled(true);
            return;
        }

        if (target == null
                || target.getWorld() == null
                || !target.getWorld().getName().equalsIgnoreCase(
                destination.worldName()
        )) {
            event.setCancelled(true);
            return;
        }

        // Vanilla-Portalteleport verhindern.
        event.setCancelled(true);
        event.setCanCreatePortal(false);

        Location finalTarget = target.clone();

        Bukkit.getScheduler().runTask(
                game.getPlugin(),
                () -> {
                    if (!event.getPlayer().isOnline()) return;

                    Player player = event.getPlayer();

                    if (player.teleport(
                            finalTarget,
                            PlayerTeleportEvent.TeleportCause.PLUGIN
                    )) {
                        player.setPortalCooldown(200);
                        initializeDestination(player);

                        BorderManager border = game.getBorderManager();

                        border.getDisplayManager().refreshAll();
                        border.getLineManager().refreshAll();

                        if (player.getWorld().getName().equalsIgnoreCase(
                                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD
                                        .worldName()
                        )) {
                            faceUnlockedExit(player);
                        }
                    }
                }
        );
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onPortalCreated(PortalCreateEvent event) {

        if (!isLevelBlockWorld(event.getWorld())) return;

        if (event.getReason() != PortalCreateEvent.CreateReason.FIRE
                && event.getReason()
                != PortalCreateEvent.CreateReason.NETHER_PAIR) {
            return;
        }

        Location location = null;

        for (BlockState state : event.getBlocks()) {
            if (state.getType() == Material.NETHER_PORTAL) {
                location = state.getLocation();
                break;
            }
        }

        if (location == null) return;

        Location portalLocation = location.clone();

        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> portalManager.registerPortal(portalLocation),
                1L
        );
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onPortalBreak(BlockBreakEvent event) {
        Block block = event.getBlock();

        if (!isLevelBlockWorld(block.getWorld())) return;

        if (block.getType() != Material.OBSIDIAN
                && block.getType() != Material.NETHER_PORTAL) {
            return;
        }

        scheduleCleanup(block.getLocation());
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onFluidFlow(BlockFromToEvent event) {

        Block target = event.getToBlock();

        if (!isLevelBlockWorld(target.getWorld())) return;
        if (target.getType() != Material.NETHER_PORTAL) return;

        scheduleCleanup(target.getLocation());
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {

        if (!isLevelBlockWorld(
                event.getBlockClicked().getWorld()
        )) return;

        if (event.getBucket() != Material.WATER_BUCKET
                && event.getBucket() != Material.LAVA_BUCKET) {
            return;
        }

        scheduleCleanup(
                event.getBlockClicked()
                        .getRelative(event.getBlockFace())
                        .getLocation()
        );
    }

    private void scheduleCleanup(Location location) {
        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> portalManager.removeInvalidPortalsNear(
                        location, 24.0
                ),
                2L
        );

        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> portalManager.removeInvalidPortalsNear(
                        location, 24.0
                ),
                10L
        );
    }

    private boolean isLevelBlockWorld(World world) {
        if (world == null) return false;

        String name = world.getName();

        return name.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        ) || name.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName()
        );
    }

    private void initializeDestination(Player player) {

        if (!player.isOnline()
                || !game.isLevelBlockPlayer(player)) {
            return;
        }

        BorderManager border = game.getBorderManager();
        World world = player.getWorld();

        if (!game.getLevelBlockGameManager().isStarted()) {
            return;
        }

        if (border.isInitialized(world)) return;

        Location location = player.getLocation()
                .getBlock().getLocation()
                .add(0.5, 0.0, 0.5);

        border.initializePortalArea(location);
    }

    private void faceUnlockedExit(Player player) {

        World world = player.getWorld();

        if (!world.getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        )) return;

        BorderManager border = game.getBorderManager();

        int x = player.getLocation().getBlockX();
        int z = player.getLocation().getBlockZ();

        int[][] directions = {
                {1, 0}, {-1, 0}, {0, 1}, {0, -1}
        };

        for (int[] direction : directions) {
            if (!border.isUnlocked(
                    world,
                    x + direction[0],
                    z + direction[1]
            )) continue;

            Location location = player.getLocation();

            float yaw;

            if (direction[0] == 1) yaw = -90.0f;
            else if (direction[0] == -1) yaw = 90.0f;
            else if (direction[1] == 1) yaw = 0.0f;
            else yaw = 180.0f;

            location.setYaw(yaw);
            player.teleport(location);
            return;
        }
    }
}
