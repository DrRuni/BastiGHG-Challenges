package runi.myddns.challenges.games.chunkrandomizer.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalListener implements Listener {

    private final ChunkRandomizerGame game;
    private final Map<UUID, World> pendingArrivals = new HashMap<>();

    public PortalListener(ChunkRandomizerGame game) {
        this.game = game;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        pendingArrivals.remove(id);
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;

        World source = event.getFrom().getWorld();
        Location to = event.getTo();
        if (to == null || !isChallengePortalWorld(source)
                || !isChallengePortalWorld(to.getWorld()) || source == to.getWorld()) return;

        World target = to.getWorld();
        pendingArrivals.put(id, target);
        Bukkit.getScheduler().runTaskLater(game.getPlugin(),
                () -> pendingArrivals.remove(id, target), 40L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        World expected = pendingArrivals.remove(player.getUniqueId());
        if (expected == null || expected != player.getWorld() || !isChallengePortalWorld(event.getFrom())) return;

        Location arrival = player.getLocation();
        game.onPortalArrival(arrival);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingArrivals.remove(event.getPlayer().getUniqueId());
    }

    private boolean isChallengePortalWorld(World world) {
        return world != null && (world.getName().equalsIgnoreCase(
                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName())
                || world.getName().equalsIgnoreCase(
                GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()));
    }
}
