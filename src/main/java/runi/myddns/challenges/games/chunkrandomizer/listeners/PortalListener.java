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
import org.bukkit.event.player.*;
import org.bukkit.event.world.PortalCreateEvent;
import runi.myddns.challenges.core.world.GamePortalRouter;
import runi.myddns.challenges.core.world.GamePortalWorldResolver;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;
import runi.myddns.challenges.games.chunkrandomizer.managers.PortalManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalListener implements Listener {

    private final ChunkRandomizerGame game;
    private final PortalManager portals;
    private final GamePortalRouter router = new GamePortalRouter();
    private final Map<UUID, World> firstPortalArrivals =
            new HashMap<>();

    public PortalListener(ChunkRandomizerGame game, PortalManager portals) {
        this.game = game;
        this.portals = portals;
    }


    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onPortal(PlayerPortalEvent event) {

        if (event.getCause()
                != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            return;
        }

        World source = event.getFrom().getWorld();

        if (!isChallengePortalWorld(source)) {
            return;
        }

        GamePortalRouter.PortalDestination destination =
                router.resolve(
                        source,
                        PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                );

        if (destination == null) return;

        World targetWorld = Bukkit.getWorld(
                destination.world().worldName()
        );


        if (targetWorld == null) return;

        Location anchor = game.getDataManager()
                .getPortalAnchor(targetWorld);

        // Erste Ankunft: Vanilla übernimmt die Portalsuche.
        if (anchor == null) {
            return;
        }

        // Ab jetzt ausschließlich im gespeicherten Ziel-Chunk.
        event.setCancelled(true);
        event.setCanCreatePortal(false);

        Location target = portals.getPortalInChunk(anchor);

        if (target == null) {
            target = portals.createPortalInChunk(anchor);
        }

        if (target == null) {
            event.getPlayer().sendMessage(
                    "§cEs konnte kein Zielportal erstellt werden."
            );
            return;
        }

        game.getBorderManager().activatePortalBorder(anchor);
        game.getDataManager().savePortalBorderOriginals(
                game.getBorderManager().getPortalBorderOriginals()
        );

        Player player = event.getPlayer();
        Location finalTarget = target.clone();

        Bukkit.getScheduler().runTask(
                game.getPlugin(),
                () -> {
                    if (!player.isOnline()) return;

                    if (player.teleport(
                            finalTarget,
                            PlayerTeleportEvent.TeleportCause.PLUGIN
                    )) {
                        player.setPortalCooldown(200);
                    }
                }
        );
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


    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onFirstPortal(PlayerPortalEvent event) {

        if (event.getCause()
                != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            return;
        }

        World source = event.getFrom().getWorld();
        World target = event.getTo().getWorld();

        if (!isChallengePortalWorld(source)
                || !isChallengePortalWorld(target)
                || source == target) {
            return;
        }

        if (game.getDataManager().getPortalAnchor(target) != null) {
            return;
        }

        UUID id = event.getPlayer().getUniqueId();

        firstPortalArrivals.put(id, target);

        // Nach 2 Sekunden nicht abgeschlossene Portalreisen entfernen.
        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> firstPortalArrivals.remove(id, target),
                40L
        );
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {

        Player player = event.getPlayer();
        UUID id = player.getUniqueId();

        World expected = firstPortalArrivals.remove(id);

        if (expected == null || expected != player.getWorld()) {
            return;
        }

        if (game.getDataManager()
                .getPortalAnchor(expected) != null) {
            return;
        }

        Location arrival = player.getLocation();

        game.getDataManager().savePortalAnchor(arrival);

        Location portal = portals.findPortalCenter(arrival);

        if (portal != null) {
            portals.registerPortal(portal);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        firstPortalArrivals.remove(
                event.getPlayer().getUniqueId()
        );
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
