
package runi.myddns.challenges.games.levelblock.listeners;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import runi.myddns.challenges.games.levelblock.LevelBlockGame;
import runi.myddns.challenges.games.levelblock.managers.BorderManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalListener implements Listener {

    private final LevelBlockGame game;
    private final Map<UUID, World> pendingPortals =
            new HashMap<>();

    public PortalListener(LevelBlockGame game) {
        this.game = game;
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onPortal(PlayerPortalEvent event) {

        TeleportCause cause = event.getCause();

        if (cause != TeleportCause.NETHER_PORTAL
                && cause != TeleportCause.END_PORTAL) {
            return;
        }

        World source = event.getFrom().getWorld();

        if (event.getTo() == null) return;

        World target = event.getTo().getWorld();

        if (!game.isLevelBlockWorld(source)
                || !game.isLevelBlockWorld(target)
                || source == target) {
            return;
        }

        UUID playerId = event.getPlayer().getUniqueId();

        pendingPortals.put(playerId, target);

        // Fehlgeschlagene Portalreisen nicht dauerhaft merken.
        game.getPlugin().getServer().getScheduler()
                .runTaskLater(
                        game.getPlugin(),
                        () -> pendingPortals.remove(playerId, target),
                        40L
                );
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        World expectedTarget = pendingPortals.remove(playerId);

        if (expectedTarget == null
                || expectedTarget != player.getWorld()) {
            return;
        }

        if (!game.getLevelBlockGameManager().isStarted()) {
            return;
        }

        BorderManager border = game.getBorderManager();

        border.initializePortalArrival(
                player.getLocation()
        );
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingPortals.remove(
                event.getPlayer().getUniqueId()
        );
    }
}
