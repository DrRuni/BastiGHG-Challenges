package runi.myddns.challenges.games.levelblock.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.levelblock.LevelBlockGame;

public class RespawnListener implements Listener {

    private final LevelBlockGame game;

    public RespawnListener(LevelBlockGame game) {
        this.game = game;
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (event.getRespawnReason() == PlayerRespawnEvent.RespawnReason.END_PORTAL) return;

        Player player = event.getPlayer();
        if (!game.isLevelBlockPlayer(player)) return;

        Location vanillaRespawn = event.getRespawnLocation();

        // Gültige Nether-Respawnanker nicht überschreiben.
        if (event.isAnchorSpawn() && vanillaRespawn.getWorld() != null
                && vanillaRespawn.getWorld().getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName())) {
            return;
        }

        // Der gespeicherte Bett-Spawn zeigt normalerweise direkt auf das Bett.
        Location stored = player.getRespawnLocation();
        if (stored != null && stored.getWorld() != null
                && stored.getWorld().getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName())) {
            Location bedTop = BedRespawnListener.topOfBed(game, stored.getBlock(), vanillaRespawn);
            if (bedTop != null) {
                event.setRespawnLocation(bedTop);
                return;
            }
        }

        // Falls Minecraft bereits einen Bett-Spawn erkannt hat, dessen Position
        // neben dem Bett liegt, suchen wir das zugehörige Bett in der Nähe.
        if (event.isBedSpawn() && vanillaRespawn.getWorld() != null
                && vanillaRespawn.getWorld().getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName())) {
            Location bedTop = BedRespawnListener.nearBedSpawn(game, vanillaRespawn, vanillaRespawn);
            if (bedTop != null) {
                event.setRespawnLocation(bedTop);
                return;
            }
        }

        World world = Bukkit.getWorld(GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName());
        if (world == null) return;

        Location start = game.getBorderManager().getDataManager().getStartLocation(world);
        event.setRespawnLocation(start != null ? start : world.getSpawnLocation());
    }
}
