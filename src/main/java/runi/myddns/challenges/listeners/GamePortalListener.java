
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
import runi.myddns.challenges.core.world.GamePortalWorldResolver;
import runi.myddns.challenges.core.world.GameWorldDefinition;

public final class GamePortalListener implements Listener {

    private final ChallengeMain plugin;

    public GamePortalListener(ChallengeMain plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPortal(PlayerPortalEvent event) {

        if (event.isCancelled()) return;

        World source = event.getFrom().getWorld();

        // Normale Serverwelten bleiben unverändert.
        if (!GamePortalWorldResolver.isManagedWorld(source)) {
            return;
        }

        TeleportCause cause = event.getCause();

        if (cause != TeleportCause.NETHER_PORTAL
                && cause != TeleportCause.END_PORTAL) {
            return;
        }

        GameWorldDefinition destination =
                GamePortalWorldResolver.resolve(source, cause);

        // Nicht erlaubte Portalverbindung.
        if (destination == null) {
            event.setCancelled(true);
            return;
        }

        World targetWorld = Bukkit.getWorld(destination.worldName());

        if (targetWorld == null) {
            event.setCancelled(true);
            plugin.getLogger().warning(
                    "Portal destination not loaded: "
                            + destination.worldName()
            );
            return;
        }

        if (cause == TeleportCause.END_PORTAL) {
            handleEndPortal(event, targetWorld);
            return;
        }

        Location currentDestination = event.getTo();

        if (currentDestination != null
                && currentDestination.getWorld() == targetWorld) {
            return;
        }

        if (currentTarget == targetWorld) {
            return;
        }

        // Sicherheitskorrektur, wenn Vanilla die
        // falsche Zielwelt ausgewählt hat.
        Location from = event.getFrom();
        double scale = GamePortalWorldResolver.netherScale(source);

        Location target = new Location(
                targetWorld,
                from.getX() * scale,
                from.getY(),
                from.getZ() * scale,
                from.getYaw(),
                from.getPitch()
        );

        event.setTo(target);
    }

    private void handleEndPortal(
            PlayerPortalEvent event,
            World targetWorld
    ) {
        Player player = event.getPlayer();
        Location target;

        if (targetWorld.getEnvironment()
                == World.Environment.THE_END) {

            target = targetWorld.getSpawnLocation();

        } else {

            Location personalSpawn = player.getRespawnLocation();

            if (personalSpawn != null
                    && personalSpawn.getWorld() == targetWorld) {
                target = personalSpawn.clone();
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

        GameWorldDefinition destination =
                GamePortalWorldResolver.resolve(
                        source,
                        TeleportCause.END_PORTAL
                );

        if (destination == null) return;

        World targetWorld = Bukkit.getWorld(destination.worldName());

        if (targetWorld == null) {
            targetWorld = plugin.getGameWorldManager()
                    .loadWorld(destination);
        }

        if (targetWorld == null) {
            plugin.getLogger().severe(
                    "End return world unavailable: "
                            + destination.worldName()
            );
            return;
        }

        Location personalSpawn =
                event.getPlayer().getRespawnLocation();

        if (personalSpawn != null
                && personalSpawn.getWorld() == targetWorld) {

            event.setRespawnLocation(personalSpawn);

        } else {

            event.setRespawnLocation(
                    targetWorld.getSpawnLocation()
            );
        }
    }
}

