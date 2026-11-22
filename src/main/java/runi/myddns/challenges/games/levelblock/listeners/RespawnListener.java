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

        if (event.isAnchorSpawn() && vanillaRespawn.getWorld() != null
                && vanillaRespawn.getWorld().getName().equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName())) {
            return;
        }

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
