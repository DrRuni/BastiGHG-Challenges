
package runi.myddns.challenges.games.mobarmybattle.listeners;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;

public final class TeamPortalListener implements Listener {

    private final MobArmyBattleGame game;

    public TeamPortalListener(MobArmyBattleGame game) {
        this.game = game;
    }

    @EventHandler(
            priority = EventPriority.LOWEST,
            ignoreCancelled = true
    )
    public void onPortal(PlayerPortalEvent event) {

        if (event.getCause() != TeleportCause.NETHER_PORTAL) {
            return;
        }

        World source = event.getFrom().getWorld();
        String worldName = source.getName().toLowerCase(
                java.util.Locale.ROOT
        );

        boolean redWorld = worldName.equals("world_rot")
                || worldName.equals("world_rot_nether");

        boolean blueWorld = worldName.equals("world_blau")
                || worldName.equals("world_blau_nether");

        if (!redWorld && !blueWorld) {
            return;
        }

        Player player = event.getPlayer();
        String team = game.getTeamManager().getPlayerTeam(player);

        // Ohne gültiges Team keine Portalreise.
        if (team == null
                || (!team.equalsIgnoreCase("rot")
                && !team.equalsIgnoreCase("blau"))) {

            event.setCancelled(true);
            return;
        }

        boolean isRed = team.equalsIgnoreCase("rot");

        // Richtige Teamwelt: Vanilla-Routing zulassen.
        if ((isRed && redWorld) || (!isRed && blueWorld)) {
            return;
        }

        // Falsche Teamwelt: Portalreise abbrechen.
        event.setCancelled(true);

        boolean nether = source.getEnvironment()
                == World.Environment.NETHER;

        String targetName = isRed
                ? (nether ? "world_rot_nether" : "world_rot")
                : (nether ? "world_blau_nether" : "world_blau");

        World targetWorld = Bukkit.getWorld(targetName);

        if (targetWorld == null) {
            return;
        }

        Bukkit.getScheduler().runTask(game.getPlugin(), () -> {

            if (!player.isOnline()) return;

            if (player.teleport(targetWorld.getSpawnLocation())) {
                player.setPortalCooldown(200);
            }
        });
    }
}