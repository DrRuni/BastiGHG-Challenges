package runi.myddns.challenges.games.mobarmybattle.managers.world;

import org.bukkit.*;
import org.bukkit.entity.Player;
import runi.myddns.challenges.games.mobarmybattle.managers.event.ArenaConfig;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class TeleportManager {

    public static void teleport(
            MobArmyBattleGame game,
            Player player,
            String worldName
    ) {

        if (player == null || worldName == null) return;

        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        saveResumeLocation(
                game,
                player,
                worldName
        );

        if (worldName.equalsIgnoreCase("world_mobarmy_lobby")) {
            if (player.teleport(getLobbySpawn(world)) && game.getTimerManager() != null) {
                game.getTimerManager().markWaveSelection(player, false);
            }
        } else {
            player.teleport(world.getSpawnLocation());
        }
    }

    public static Location getLobbySpawn(World world) {

        return new Location(
                world,
                random(3.0, 6.0),
                69.0,
                random(-2.5, 0.5),
                -90.0f,
                0.0f
        );
    }

    public static void teleportToWaveSelection(
            MobArmyBattleGame game,
            Player player
    ) {

        String team = game.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.no-team"
                    )
            );
            return;
        }

        World world = Bukkit.getWorld("world_mobarmy_lobby");
        if (world == null) {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.lobby-world-not-loaded"
                    )
            );
            return;
        }

        Location target;

        if (team.equalsIgnoreCase("rot")) {
            target = new Location(world, 104.5, 75.0, -98.5, 0f, 27f);
        } else if (team.equalsIgnoreCase("blau")) {
            target = new Location(world, 75.5, 75.0, -98.5, 0f, 27f);
        } else {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.invalid-team",
                            "team",
                            team
                    )
            );
            return;
        }

        game.getTimerManager().markWaveSelection(player, player.teleport(target));
    }

    public static void teleportToArena(
            MobArmyBattleGame game,
            Player player
    ){

        String team = game.getTeamManager().getPlayerTeam(player);
        if (team == null || team.equalsIgnoreCase("Kein Team")) {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.no-team"
                    )
            );
            return;
        }

        ArenaConfig.ArenaData arena = game.getArenaConfig().getActiveArena();

        if (arena == null) {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.no-active-arena"
                    )
            );
            return;
        }

        Location configuredSpawn = game.getArenaConfig().getTeamSpawn(team);

        if (configuredSpawn == null) {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.no-arena-spawn",
                            "team",
                            team
                    )
            );
            return;
        }

        World currentWorld = Bukkit.getWorld(arena.world());

        if (currentWorld == null) {
            player.sendMessage(
                    game.getLanguageManager().getComponent(
                            "teleport-manager.arena-world-not-loaded"
                    )
            );
            return;
        }

        Location target = new Location(
                currentWorld,
                configuredSpawn.getX(),
                configuredSpawn.getY(),
                configuredSpawn.getZ(),
                configuredSpawn.getYaw(),
                configuredSpawn.getPitch()
        );

        player.teleport(target);
    }

    private static void saveResumeLocation(
            MobArmyBattleGame game,
            Player player,
            String targetWorldName
    ){

        if (player == null || targetWorldName == null) return;
        if (!targetWorldName.equalsIgnoreCase("world_mobarmy_lobby")) return;

        String currentWorldName =
                player.getWorld()
                        .getName()
                        .toLowerCase(Locale.ROOT);

        boolean isTeamWorld =
                currentWorldName.equals("world_rot") ||
                        currentWorldName.equals("world_blau") ||
                        currentWorldName.equals("world_rot_nether") ||
                        currentWorldName.equals("world_blau_nether");

        if (!isTeamWorld) return;

        game.getEventResume().savePlayerLastLocation(player);
    }

    private static double random(double min, double max) {
        if (min == max) return min;
        return ThreadLocalRandom.current().nextDouble(
                Math.min(min, max),
                Math.max(min, max)
        );
    }

}
