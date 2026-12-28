package runi.myddns.challenges.games.mobarmybattle.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.mobarmybattle.managers.world.ResumeManager;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;
import runi.myddns.challenges.games.mobarmybattle.managers.world.TeleportManager;

import java.io.File;
import java.util.Locale;

@SuppressWarnings("unused")
public class PlayerRespawnListener implements Listener {

    private final MobArmyBattleGame game;

    public PlayerRespawnListener(MobArmyBattleGame game) {
        this.game = game;
    }

    public Location resolveRespawn(PlayerRespawnEvent event) {

        Player player = event.getPlayer();

        if (!game.isMobArmyPlayer(player)) return null;

        Bukkit.getScheduler().runTask(
                game.getPlugin(),
                () -> {

                    if (canApply(player)) {

                        game.getWorldSettingsManager()
                                .applyPlayerSettings(player);
                    }
                }
        );

        int phase = game.getEventResume().loadPhase();

        // Lobby
        if (phase == ResumeManager.PHASE_LOBBY) {
            return lobbySpawn();
        }

        String team = game.getTeamManager()
                .getPlayerTeam(player);

        String teamWorld = getTeamWorldName(team);

        // Spieler ohne gültiges Team
        if (teamWorld == null) {
            return lobbySpawn();
        }

        Location target;

        switch (phase) {

            // ====================================================
            // TEAMWELT
            // ====================================================

            case ResumeManager.PHASE_TEAMWELT -> {

                World anchorWorld =
                        event.getRespawnLocation().getWorld();

                // Gültiger Respawnanker im eigenen Nether
                if (event.isAnchorSpawn()
                        && player.getWorld().getEnvironment()
                        == World.Environment.NETHER
                        && anchorWorld != null
                        && anchorWorld.getName()
                        .equalsIgnoreCase(teamWorld + "_nether")) {

                    return null;
                }

                // Eigenes Teambett
                target = getTeamBedSpawn(player, teamWorld);

                // Teamweltspawn
                if (target == null) {

                    target = getTeamWorldSpawn(teamWorld);
                }
            }

            // ====================================================
            // WAVEAUSWAHL
            // ====================================================

            case ResumeManager.PHASE_WAVEAUSWAHL -> {

                target = getWaveAuswahlTeamSpawnFromFile(player);

                giveArenaCompassAfterRespawn(player);
            }

            // ====================================================
            // ARENA
            // ====================================================

            case ResumeManager.PHASE_ARENA -> {

                target = getArenaBedSpawn(player);

                if (target == null) {

                    target = getArenaTeamSpawnFromFile(player);
                }

                giveArenaCompassAfterRespawn(player);
            }

            // ====================================================
            // FALLBACK
            // ====================================================

            default -> {

                return lobbySpawn();
            }
        }

        return target != null
                ? target
                : lobbySpawn();
    }

    private boolean canApply(Player player) {

        return game.isLoaded()
                && player.isOnline()
                && game.isMobArmyPlayer(player);
    }

    @EventHandler
    public void onTotemPop(EntityResurrectEvent event) {

        if (event.isCancelled()) {
            return;
        }

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (!canApply(player)) return;

        Bukkit.getScheduler().runTaskLater(game.getPlugin(), () -> {
            if (!canApply(player)) {
                return;
            }

            game.getWorldSettingsManager().applyPlayerSettings(player);

        }, 1L);
    }

    @EventHandler
    public void onMilkDrink(PlayerItemConsumeEvent event) {

        if (event.isCancelled()) return;

        if (event.getItem().getType() != Material.MILK_BUCKET) {
            return;
        }

        Player player = event.getPlayer();
        if (!canApply(player)) return;

        Bukkit.getScheduler().runTaskLater(game.getPlugin(), () -> {
            if (!canApply(player)) {
                return;
            }

            game.getWorldSettingsManager().applyPlayerSettings(player);

        }, 2L);
    }

    private Location lobbySpawn() {

        World world = Bukkit.getWorld(
                GameWorldDefinition.MOB_ARMY_LOBBY.worldName()
        );

        return world == null
                ? null
                : TeleportManager.getLobbySpawn(world);
    }

    private Location getWaveAuswahlTeamSpawnFromFile(Player player) {
        File file = new File(game.getDataFolder(), "spawns.yml");

        if (!file.exists()) {
            game.getPlugin().getLogger().warning("spawns.yml wurde nicht gefunden!");
            return null;
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection section = config.getConfigurationSection("wave-auswahl");
        if (section == null) {
            game.getPlugin().getLogger().warning("wave-auswahl wurde in spawns.yml nicht gefunden!");
            return null;
        }

        String worldName = section.getString("world");
        if (worldName == null) {
            game.getPlugin().getLogger().warning("wave-auswahl.world fehlt in spawns.yml!");
            return null;
        }

        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            game.getPlugin().getLogger().warning("Wave-Auswahl-Welt '" + worldName + "' wurde nicht gefunden!");
            return null;
        }

        String team = game.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            game.getPlugin().getLogger().warning("Spieler " + player.getName() + " hat kein Team für Wave-Auswahl-Respawn.");
            return null;
        }

        team = team.toLowerCase(Locale.ROOT);

        if (!team.equals("rot") && !team.equals("blau")) {
            game.getPlugin().getLogger().warning("Ungültiges Team für Wave-Auswahl-Respawn: " + team);
            return null;
        }

        java.util.List<Double> spawn = section.getDoubleList(team + ".teamspawn");

        if (spawn.size() < 5) {
            game.getPlugin().getLogger().warning("wave-auswahl." + team + ".teamspawn fehlt oder ist ungültig!");
            return null;
        }

        double x = spawn.get(0);
        double y = spawn.get(1);
        double z = spawn.get(2);
        float yaw = spawn.get(3).floatValue();
        float pitch = spawn.get(4).floatValue();

        return new Location(world, x, y, z, yaw, pitch);
    }

    private Location getArenaTeamSpawnFromFile(Player player) {

        String team = game.getTeamManager().getPlayerTeam(player);

        if (team == null) {
            game.getPlugin().getLogger().warning(
                    "Spieler " + player.getName()
                            + " hat kein Team für Arena-Respawn."
            );
            return null;
        }

        if (!team.equalsIgnoreCase("rot")
                && !team.equalsIgnoreCase("blau")) {

            game.getPlugin().getLogger().warning(
                    "Ungültiges Team für Arena-Respawn: " + team
            );
            return null;
        }

        Location spawn = game.getArenaConfig().getTeamSpawn(team);

        if (spawn == null) {
            game.getPlugin().getLogger().warning(
                    "Kein Teamspawn für Team " + team
                            + " in der aktiven Arena gefunden!"
            );
            return null;
        }

        return spawn.clone();
    }

    private void giveArenaCompassAfterRespawn(Player player) {

        if (!canApply(player)) return;

        Bukkit.getScheduler().runTaskLater(game.getPlugin(), () -> {

            if (!canApply(player)) return;

            if (!game.getWorldSettings().isArenaCompassEnabled()) {
                return;
            }

            game.getArenaCompassManager().giveMonsterCompass(player);
        }, 2L);
    }

    private String getTeamWorldName(String team) {
        if ("rot".equalsIgnoreCase(team)) {
            return "world_rot";
        } else if ("blau".equalsIgnoreCase(team)) {
            return "world_blau";
        }
        return null;
    }

    private Location getTeamBedSpawn(Player player, String teamWorldName) {
        if (teamWorldName == null) return null;

        Location bed = player.getRespawnLocation();
        if (bed == null || bed.getWorld() == null) return null;

        if (bed.getWorld().getName().equalsIgnoreCase(teamWorldName)) {
            return bed;
        }

        return null;
    }

    private Location getArenaBedSpawn(Player player) {
        Location bed = player.getRespawnLocation();

        if (bed == null || bed.getWorld() == null) {
            return null;
        }

        if (!bed.getWorld().getName().equalsIgnoreCase("world_mobarmy_arena")) {
            return null;
        }

        return bed;
    }

    private Location getTeamWorldSpawn(String teamWorldName) {
        if (teamWorldName == null) return null;

        World teamWorld = Bukkit.getWorld(teamWorldName);
        if (teamWorld == null) return null;

        return teamWorld.getSpawnLocation();
    }
}