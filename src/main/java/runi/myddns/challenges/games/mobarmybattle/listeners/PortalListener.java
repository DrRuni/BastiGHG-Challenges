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
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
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

    @EventHandler
    public void onPortal(PlayerPortalEvent e) {

        if (e.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;

        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        long now = System.currentTimeMillis();

        Long last = lastPortalUse.get(id);
        if (last != null && now - last < VANILLA_COOLDOWN) return;

        World fromWorld = e.getFrom().getWorld();
        if (fromWorld == null) return;

        String team = game.getTeamManager().getPlayerTeam(p);
        if (team == null) return;

        PortalManager pm = game.getPortalManager();

        String overworldName, netherName;
        if (team.equalsIgnoreCase("rot")) {
            overworldName = "world_rot";
            netherName = "world_rot_nether";
        } else if (team.equalsIgnoreCase("blau")) {
            overworldName = "world_blau";
            netherName = "world_blau_nether";
        } else return;

        Location target = null;

        // 🌍 OVERWORLD → NETHER
        if (fromWorld.getName().equalsIgnoreCase(overworldName)) {

            World nether = Bukkit.getWorld(netherName);
            if (nether == null) return;

            Location portalCenter = pm.findPortalCenter(e.getFrom());
            if (portalCenter == null) {
                e.setCancelled(true);
                return;
            }

            pm.registerPortal(portalCenter);

            Location search = portalCenter.clone();
            search.setWorld(nether);
            search.setX(portalCenter.getX() / 8.0);
            search.setZ(portalCenter.getZ() / 8.0);

            target = pm.getNearestPortal(search);
            if (target == null) {
                target = pm.createNetherPortal(nether, portalCenter);
            }
        }

        // 🔥 NETHER → OVERWORLD
        else if (fromWorld.getName().equalsIgnoreCase(netherName)) {

            World overworld = Bukkit.getWorld(overworldName);
            if (overworld == null) return;

            Location portalCenter = pm.findPortalCenter(e.getFrom());
            if (portalCenter == null) {
                e.setCancelled(true);
                return;
            }

            pm.registerPortal(portalCenter);

            Location search = portalCenter.clone();
            search.setWorld(overworld);
            search.setX(portalCenter.getX() * 8.0);
            search.setZ(portalCenter.getZ() * 8.0);

            target = pm.getNearestPortal(search);
            if (target == null) {
                target = pm.createOverworldPortal(overworld, portalCenter);
            }
        }

        if (target == null) return;

        e.setCancelled(true);
        e.setCanCreatePortal(false);

        lastPortalUse.put(id, now);
        Location finalTarget = target.clone();

        Bukkit.getScheduler().runTask(game.getPlugin(), () -> {
            p.teleport(finalTarget, PlayerTeleportEvent.TeleportCause.PLUGIN);
            p.setPortalCooldown(200);
        });
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;

        World to = e.getTo().getWorld();

        if (to != null
                && to.getName().equalsIgnoreCase("world_nether")) {
            e.setCancelled(true);
        }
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