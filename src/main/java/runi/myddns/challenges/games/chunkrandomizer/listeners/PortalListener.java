package runi.myddns.challenges.games.chunkrandomizer.listeners;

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
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;
import runi.myddns.challenges.games.chunkrandomizer.managers.PortalManager;

public final class PortalListener implements Listener {

    private final ChunkRandomizerGame game;
    private final PortalManager portals;

    public PortalListener(ChunkRandomizerGame game, PortalManager portals) {
        this.game = game;
        this.portals = portals;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;
        World source = event.getFrom().getWorld();
        if (!game.getPlugin().getGameWorldManager().isGameWorld(source, game.getId())) return;

        GameWorldDefinition destination = GamePortalWorldResolver.resolve(
                source, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL);
        event.setCancelled(true);
        event.setCanCreatePortal(false);
        if (destination == null) return;

        World destinationWorld = Bukkit.getWorld(destination.worldName());
        if (destinationWorld == null) return;

        Location sourcePortal = portals.findPortalCenter(event.getFrom());
        if (sourcePortal == null) return;
        portals.registerPortal(sourcePortal);

        Location search = sourcePortal.clone();
        search.setWorld(destinationWorld);
        double scale = GamePortalWorldResolver.netherScale(source);
        search.setX(sourcePortal.getX() * scale);
        search.setZ(sourcePortal.getZ() * scale);

        Location target = portals.getNearestPortal(search);
        if (target == null) {
            target = source.getEnvironment() == World.Environment.NETHER
                    ? portals.createOverworldPortal(destinationWorld, sourcePortal)
                    : portals.createNetherPortal(destinationWorld, sourcePortal);
        }
        if (target == null || target.getWorld() != destinationWorld) return;

        Player player = event.getPlayer();
        Location finalTarget = target.clone();
        Bukkit.getScheduler().runTask(game.getPlugin(), () -> {
            if (!player.isOnline()) return;
            if (player.teleport(finalTarget, PlayerTeleportEvent.TeleportCause.PLUGIN)) {
                player.setPortalCooldown(200);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPortalCreated(PortalCreateEvent event) {
        if (!isChallengePortalWorld(event.getWorld())) return;
        if (event.getReason() != PortalCreateEvent.CreateReason.FIRE
                && event.getReason() != PortalCreateEvent.CreateReason.NETHER_PAIR) return;
        for (BlockState state : event.getBlocks()) {
            if (state.getType() != Material.NETHER_PORTAL) continue;
            Location location = state.getLocation();
            Bukkit.getScheduler().runTaskLater(game.getPlugin(),
                    () -> portals.registerPortal(location), 1L);
            break;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!isChallengePortalWorld(block.getWorld())) return;
        if (block.getType() == Material.OBSIDIAN || block.getType() == Material.NETHER_PORTAL) {
            cleanup(block.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (!isChallengePortalWorld(event.getToBlock().getWorld())) return;
        if (event.getToBlock().getType() == Material.NETHER_PORTAL) {
            cleanup(event.getToBlock().getLocation());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent event) {
        if (!isChallengePortalWorld(event.getBlockClicked().getWorld())) return;
        if (event.getBucket() == Material.WATER_BUCKET || event.getBucket() == Material.LAVA_BUCKET) {
            cleanup(event.getBlockClicked().getRelative(event.getBlockFace()).getLocation());
        }
    }

    private boolean isChallengePortalWorld(World world) {
        return world != null && (world.getName().equalsIgnoreCase(
                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName())
                || world.getName().equalsIgnoreCase(
                GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()));
    }

    private void cleanup(Location location) {
        Bukkit.getScheduler().runTaskLater(game.getPlugin(),
                () -> portals.removeInvalidPortalsNear(location, 24.0), 2L);
        Bukkit.getScheduler().runTaskLater(game.getPlugin(),
                () -> portals.removeInvalidPortalsNear(location, 24.0), 10L);
    }
}
