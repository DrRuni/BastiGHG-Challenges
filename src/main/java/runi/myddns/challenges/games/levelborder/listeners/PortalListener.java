
package runi.myddns.challenges.games.levelborder.listeners;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import runi.myddns.challenges.games.levelborder.LevelBorderGame;
import runi.myddns.challenges.games.levelborder.managers.LevelBorderManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalListener implements Listener {

    private final LevelBorderGame game;
    private final LevelBorderManager borderManager;
    private final Map<UUID, World> pendingPortals = new HashMap<>();

    public PortalListener(
            LevelBorderGame game,
            LevelBorderManager borderManager
    ) {
        this.game = game;
        this.borderManager = borderManager;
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

        if (!game.isLevelBorderWorld(source)
                || !game.isLevelBorderWorld(target)
                || source == target) {
            return;
        }

        UUID id = event.getPlayer().getUniqueId();

        pendingPortals.put(id, target);

        // Fehlgeschlagene Portalreisen wieder entfernen.
        game.getPlugin().getServer().getScheduler()
                .runTaskLater(
                        game.getPlugin(),
                        () -> pendingPortals.remove(id, target),
                        40L
                );
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {

        Player player = event.getPlayer();
        UUID id = player.getUniqueId();

        World expected = pendingPortals.remove(id);

        if (expected == null || expected != player.getWorld()) {
            return;
        }

        if (!borderManager.getData().isActive()) {
            return;
        }

        borderManager.initializeDimensionBorder(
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
