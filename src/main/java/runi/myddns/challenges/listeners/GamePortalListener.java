
package runi.myddns.challenges.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.world.GamePortalRouter;
import runi.myddns.challenges.core.world.GameWorldDefinition;

public final class GamePortalListener implements Listener {

    private final ChallengeMain plugin;
    private final GamePortalRouter router = new GamePortalRouter();

    public GamePortalListener(ChallengeMain plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST,
            ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {

        World source = event.getFrom().getWorld();
        TeleportCause cause = event.getCause();

        String worldName = source.getName();

        if (worldName.equalsIgnoreCase("world_challenges_lobby")
                || worldName.equalsIgnoreCase("world_mobarmy_lobby")
                || worldName.equalsIgnoreCase("world_mobarmy_arena")) {

            event.setCancelled(true);
            return;
        }

        if (!router.isPortalWorld(source)) return;

        if (cause != TeleportCause.NETHER_PORTAL
                && cause != TeleportCause.END_PORTAL) {
            return;
        }

        if (cause == TeleportCause.NETHER_PORTAL
                && !router.isGameWorld(source, "levelblock")
                && !router.isGameWorld(source, "levelborder")
                && !router.isGameWorld(source, "chunkrandomizer")
                && !router.isGameWorld(source, "mobarmybattle")) {
            return;
        }

        GamePortalRouter.PortalDestination destination =
                router.resolve(source, cause);

        if (destination == null) {
            event.setCancelled(true);
            return;
        }

        GameWorldDefinition definition = destination.world();

        World targetWorld = Bukkit.getWorld(
                definition.worldName()
        );

        if (targetWorld == null) {
            event.setCancelled(true);

            plugin.getLogger().warning(
                    "Portal destination not loaded: "
                            + definition.worldName()
            );
            return;
        }

        if (cause == TeleportCause.END_PORTAL) {
            handleEndPortal(event, targetWorld);
            return;
        }

        Location from = event.getFrom();
        double scale = destination.coordinateScale();

        Location target = new Location(
                targetWorld,
                from.getX() * scale,
                from.getY(),
                from.getZ() * scale,
                from.getYaw(),
                from.getPitch()
        );

        // Paper sucht bzw. erzeugt das Zielportal.
        event.setTo(target);
        event.setCanCreatePortal(true);
    }

    private void handleEndPortal(
            PlayerPortalEvent event,
            World targetWorld
    ) {
        Player player = event.getPlayer();
        Location target;

        if (targetWorld.getEnvironment()
                == World.Environment.THE_END) {

            target = event.getTo().clone();
            target.setWorld(targetWorld);

        } else {

            Location spawn = player.getRespawnLocation();

            if (spawn != null
                    && spawn.getWorld() == targetWorld) {
                target = spawn.clone();
            } else {
                target = targetWorld.getSpawnLocation();
            }
        }

        event.setTo(target);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEndReturn(PlayerRespawnEvent event) {

        if (event.getRespawnReason()
                != PlayerRespawnEvent.RespawnReason.END_PORTAL) {
            return;
        }

        World source = event.getPlayer().getWorld();

        GamePortalRouter.PortalDestination destination =
                router.resolve(source, TeleportCause.END_PORTAL);

        if (destination == null) return;

        GameWorldDefinition definition = destination.world();

        World targetWorld = Bukkit.getWorld(
                definition.worldName()
        );

        if (targetWorld == null) {
            targetWorld = plugin.getGameWorldManager()
                    .loadWorld(definition);
        }

        if (targetWorld == null) {
            plugin.getLogger().warning(
                    "End return world unavailable: "
                            + definition.worldName()
            );
            return;
        }

        Location spawn =
                event.getPlayer().getRespawnLocation();

        if (spawn != null
                && spawn.getWorld() == targetWorld) {

            event.setRespawnLocation(spawn);

        } else {
            event.setRespawnLocation(
                    targetWorld.getSpawnLocation()
            );
        }
    }
}
