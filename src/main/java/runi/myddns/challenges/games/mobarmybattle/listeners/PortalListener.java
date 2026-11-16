package runi.myddns.challenges.games.mobarmybattle.listeners;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import runi.myddns.challenges.core.world.GamePortalWorldResolver;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.mobarmybattle.managers.world.PortalManager;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@SuppressWarnings("unused")
public class PortalListener implements Listener {

    private final MobArmyBattleGame game;
    private final Map<UUID, Long> lastPortalUse = new HashMap<>();
    private static final long VANILLA_COOLDOWN = 3000;

    public PortalListener(MobArmyBattleGame game) {
        this.game = game;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (e.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;
        World source = e.getFrom().getWorld();
        if (!isTeamWorld(source)) return;

        GameWorldDefinition destination = GamePortalWorldResolver.resolve(
                source, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL);
        // Beim Fehlschlag niemals Vanilla auf eine fremde Welt ausweichen lassen.
        e.setCancelled(true);
        e.setCanCreatePortal(false);
        if (destination == null) return;

        Player player = e.getPlayer();
        String team = game.getTeamManager().getPlayerTeam(player);
        if (team == null) return;
        String expectedTeam = source.getName().startsWith("world_rot") ? "rot" : "blau";
        if (!expectedTeam.equalsIgnoreCase(team)) return;

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long last = lastPortalUse.get(id);
        if (last != null && now - last < VANILLA_COOLDOWN) return;

        World destWorld = Bukkit.getWorld(destination.worldName());
        if (destWorld == null) return;
        PortalManager manager = game.getPortalManager();
        Location sourcePortal = manager.findPortalCenter(e.getFrom());
        if (sourcePortal == null) return;
        manager.registerPortal(sourcePortal);

        Location search = sourcePortal.clone();
        search.setWorld(destWorld);
        double scale = GamePortalWorldResolver.netherScale(source);
        search.setX(sourcePortal.getX() * scale);
        search.setZ(sourcePortal.getZ() * scale);

        Location target = manager.getNearestPortal(search);
        if (target == null) {
            target = source.getEnvironment() == World.Environment.NETHER
                    ? manager.createOverworldPortal(destWorld, sourcePortal)
                    : manager.createNetherPortal(destWorld, sourcePortal);
        }
        if (target == null || target.getWorld() != destWorld) return;

        lastPortalUse.put(id, now);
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

        if (event.getReason() != PortalCreateEvent.CreateReason.FIRE
                && event.getReason() != PortalCreateEvent.CreateReason.NETHER_PAIR) {
            return;
        }

        World world = event.getWorld();

        if (!isTeamWorld(world)) return;

        Location portalBlock = null;

        for (BlockState state : event.getBlocks()) {
            if (state.getType() == Material.NETHER_PORTAL) {
                portalBlock = state.getLocation();
                break;
            }
        }

        if (portalBlock == null) return;

        Location location = portalBlock.clone();

        Bukkit.getScheduler().runTaskLater(game.getPlugin(), () -> {

            Location center = game.getPortalManager()
                    .findPortalCenter(location);

            if (center != null) {
                game.getPortalManager().registerPortal(center);
            }

        }, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPortalBreak(BlockBreakEvent event) {

        Block block = event.getBlock();

        if (!isTeamWorld(block.getWorld())) return;

        if (block.getType() != Material.OBSIDIAN
                && block.getType() != Material.NETHER_PORTAL) {
            return;
        }

        scheduleCleanup(block.getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFluidFlow(BlockFromToEvent event) {

        Block target = event.getToBlock();

        if (!isTeamWorld(target.getWorld())) return;
        if (target.getType() != Material.NETHER_PORTAL) return;

        scheduleCleanup(target.getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {

        if (!isTeamWorld(event.getBlockClicked().getWorld())) return;

        if (event.getBucket() != Material.WATER_BUCKET
                && event.getBucket() != Material.LAVA_BUCKET) {
            return;
        }

        Location location = event.getBlockClicked()
                .getRelative(event.getBlockFace())
                .getLocation();

        scheduleCleanup(location);
    }

    private void scheduleCleanup(Location location) {

        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> game.getPortalManager()
                        .removeInvalidPortalsNear(location, 24.0),
                2L
        );

        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> game.getPortalManager()
                        .removeInvalidPortalsNear(location, 24.0),
                10L
        );
    }

    private boolean isTeamWorld(World world) {

        if (world == null) return false;

        return switch (world.getName().toLowerCase(java.util.Locale.ROOT)) {
            case "world_rot",
                 "world_rot_nether",
                 "world_blau",
                 "world_blau_nether" -> true;
            default -> false;
        };
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        lastPortalUse.remove(e.getPlayer().getUniqueId());
    }
}