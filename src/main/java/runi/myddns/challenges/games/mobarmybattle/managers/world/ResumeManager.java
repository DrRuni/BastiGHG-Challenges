package runi.myddns.challenges.games.mobarmybattle.managers.world;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import runi.myddns.challenges.games.mobarmybattle.managers.event.MobSaveManager;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;

import java.util.Locale;
import java.util.logging.Level;
import java.io.File;
import java.io.IOException;

public class ResumeManager {

    private final MobArmyBattleGame game;

    private final File file;
    private final FileConfiguration config;
    private boolean suppressSave = false;
    private final PlayerLocationManager locationManager;

    public static final int PHASE_LOBBY = 0;
    public static final int PHASE_TEAMWELT = 1;
    public static final int PHASE_WAVEAUSWAHL = 2;
    public static final int PHASE_ARENA = 3;

    public ResumeManager(MobArmyBattleGame game) {
        this.game = game;

        this.file = new File(game.getDataFolder(), "gamedata.yml");
        this.config = YamlConfiguration.loadConfiguration(file);

        this.locationManager = new PlayerLocationManager(config);
    }

    private void saveConfig() {
        if (suppressSave) return;

        try {
            config.save(file);
        } catch (IOException e) {
            game.getPlugin().getLogger().log(
                    Level.SEVERE,
                    "Failed to save gamedata.yml.",
                    e
            );
        }
    }

    public void saveActiveArenaId(String arenaId) {
        config.set("arena.active", arenaId);
        saveConfig();
    }

    public void savePhase(int phase) {
        config.set("phase", phase);
        saveConfig();
    }

    public int loadPhase() {
        return config.getInt("phase", PHASE_LOBBY);
    }

    public void saveTimerState(
            int time,
            boolean forward
    ) {
        saveTimerState(
                time,
                forward,
                loadTimerTotalSeconds()
        );
    }

    public void saveTimerState(
            long time,
            boolean forward,
            long totalSeconds
    ) {

        config.set(
                "timer.time",
                Math.max(0L, time)
        );

        config.set(
                "timer.forward",
                forward
        );

        config.set(
                "timer.total-seconds",
                Math.max(0L, totalSeconds)
        );

        saveConfig();
    }

    public int loadTimerTime() {

        return Math.clamp(
                config.getLong("timer.time", 3600L),
                0,
                Integer.MAX_VALUE
        );
    }

    public long loadTimerTotalSeconds() {

        if (config.contains("timer.total-seconds")) {
            return Math.max(
                    0L,
                    config.getLong("timer.total-seconds")
            );
        }

        if (loadPhase() == PHASE_LOBBY) {
            return loadTimerTime();
        }

        return Math.max(
                3600L,
                loadTimerTime()
        );
    }

    public boolean loadTimerDirection() {

        return config.getBoolean(
                "timer.forward",
                false
        );
    }

    public void savePlayerSpawn(Player player, Location loc) {
        locationManager.saveSpawn(player, loc);
        saveConfig();
    }

    public void savePlayerLastLocation(Player player) {
        if (player == null) return;

        locationManager.saveLastLocation(player);
        saveConfig();
    }

    public boolean restorePlayerPosition(Player player) {
        if (player == null) return false;

        Location last = locationManager.getLastLocation(player);
        if (last != null) {
            player.teleport(last);
            return true;
        }

        Location spawn = locationManager.getSpawn(player);
        if (spawn != null) {
            player.teleport(spawn);
            return true;
        }

        return false;
    }

    public boolean isEventStarted() {
        return config.getBoolean("event.started", false);
    }

    public boolean isEventPaused() {
        return config.getBoolean("event.paused", false);
    }

    public void setEventStarted(boolean value) {
        config.set("event.started", value);
        saveConfig();
    }

    public void setEventPaused(boolean value) {
        config.set("event.paused", value);
        saveConfig();
    }

    public boolean resumeEvent(Player initiator) {

        if (game.getTimerManager().isTransitioning()) return false;
        if (!isEventStarted()) {
            broadcast(
                    lang("resume-manager.not-started")
            );
            return false;
        }

        if (!isEventPaused()) {
            broadcast(
                    lang("resume-manager.already-running")
            );
            return false;
        }

        String initiatorTeam =
                game.getTeamManager()
                        .getPlayerTeam(initiator);

        if (initiatorTeam == null
                || initiatorTeam.equalsIgnoreCase("Kein Team")) {

            initiator.sendMessage(
                    lang("resume-manager.no-team")
            );

            game.getTeamSelectionGUI()
                    .openGUI(initiator);

            return false;
        }

        int phase = loadPhase();

        java.util.List<Player> playersWithoutTeam =
                new java.util.ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (!game.isMobArmyPlayer(player)) {
                continue;
            }

            String team =
                    game.getTeamManager()
                            .getPlayerTeam(player);

            if (team == null
                    || team.equalsIgnoreCase("Kein Team")) {

                playersWithoutTeam.add(player);
            }
        }

        if (!playersWithoutTeam.isEmpty()) {

            initiator.sendMessage(
                    net.kyori.adventure.text.minimessage.MiniMessage
                            .miniMessage()
                            .deserialize("""
                        <yellow>⚠ Es befinden sich noch Spieler ohne Team in der Lobby.</yellow>
                        <gray>Diese können ein Team auswählen, die Abstimmung abwarten und danach erneut auf START klicken.</gray>""")
            );
        }

        game.getTimerManager().stopTimer();
        game.getTimerManager().updateBossBar();

        if (phase == PHASE_TEAMWELT) {

            for (Player p : Bukkit.getOnlinePlayers()) {

                if (!game.isMobArmyPlayer(p)) {
                    continue;
                }

                String team =
                        game.getTeamManager()
                                .getPlayerTeam(p);

                if (team == null
                        || team.equalsIgnoreCase("Kein Team")) {
                    continue;
                }

                String worldName = null;

                if ("rot".equalsIgnoreCase(team)) {
                    worldName = "world_rot";
                } else if ("blau".equalsIgnoreCase(team)) {
                    worldName = "world_blau";
                }

                if (worldName == null) {
                    continue;
                }

                World teamWorld = Bukkit.getWorld(worldName);

                if (teamWorld == null) {
                    continue;
                }

                Location last =
                        locationManager.getLastLocation(p);

                Location current =
                        p.getLocation();

                Location target;

                if (isInPlayersTeamWorldGroup(p, current)) {

                    target = current;

                } else if (last != null
                        && isInPlayersTeamWorldGroup(p, last)) {

                    target = last;

                } else {

                    target =
                            teamWorld.getSpawnLocation();
                }

                p.teleport(target);

                p.setGameMode(
                        org.bukkit.GameMode.SURVIVAL
                );

                p.setInvulnerable(false);
            }

            game.getTimerManager().setForward(false);
            game.getTimerManager().startTimer();
            if (game.getTimerManager().isTransitioning()) return true;

            game.getMobSaveManager().setMobSaveMode(
                    MobSaveManager.MobSaveMode.ENABLED
            );

            setEventStarted(true);
            setEventPaused(false);

            broadcast(
                    lang("resume-manager.resumed-team-world")
            );

            sendJoinHintToPlayersWithoutTeam(
                    playersWithoutTeam
            );

            return true;
        }

        if (phase == PHASE_WAVEAUSWAHL) {

            for (Player p : Bukkit.getOnlinePlayers()) {

                if (!game.isMobArmyPlayer(p)) {
                    continue;
                }

                String team =
                        game.getTeamManager()
                                .getPlayerTeam(p);

                if (team == null
                        || team.equalsIgnoreCase("Kein Team")) {
                    continue;
                }

                TeleportManager.teleportToWaveSelection(
                        game,
                        p
                );

                p.setGameMode(
                        org.bukkit.GameMode.SURVIVAL
                );

                p.setInvulnerable(false);

                savePlayerSpawn(
                        p,
                        p.getLocation()
                );
            }

            game.getTimerManager().setForward(true);
            game.getTimerManager().startTimer();

            game.getMobSaveManager().setMobSaveMode(
                    MobSaveManager.MobSaveMode.DISABLED
            );

            setEventStarted(true);
            setEventPaused(false);

            broadcast(
                    lang("resume-manager.resumed-wave-selection")
            );

            sendJoinHintToPlayersWithoutTeam(
                    playersWithoutTeam
            );

            return true;
        }

        if (phase == PHASE_ARENA) {

            for (Player p : Bukkit.getOnlinePlayers()) {

                if (!game.isMobArmyPlayer(p)) {
                    continue;
                }

                String team =
                        game.getTeamManager()
                                .getPlayerTeam(p);

                if (team == null
                        || team.equalsIgnoreCase("Kein Team")) {
                    continue;
                }

                TeleportManager.teleportToArena(
                        game,
                        p
                );

                p.setGameMode(
                        org.bukkit.GameMode.SURVIVAL
                );

                p.setInvulnerable(false);

                savePlayerSpawn(
                        p,
                        p.getLocation()
                );
            }

            game.getTimerManager().setForward(true);
            game.getTimerManager().startTimer();

            game.getMobSaveManager().setMobSaveMode(
                    MobSaveManager.MobSaveMode.DISABLED
            );

            setEventStarted(true);
            setEventPaused(false);

            broadcast(
                    lang("resume-manager.resumed-arena")
            );

            sendJoinHintToPlayersWithoutTeam(
                    playersWithoutTeam
            );

            return true;
        }

        broadcast(
                lang("resume-manager.unknown-phase")
        );

        return false;
    }

    public boolean isInPlayersTeamWorldGroup(Player player, Location loc) {
        if (player == null || loc == null || loc.getWorld() == null) return false;

        String team = game.getTeamManager().getPlayerTeam(player);
        String worldName =
                loc.getWorld()
                        .getName()
                        .toLowerCase(Locale.ROOT);

        if ("rot".equalsIgnoreCase(team)) {
            return worldName.equals("world_rot") || worldName.equals("world_rot_nether");
        }

        if ("blau".equalsIgnoreCase(team)) {
            return worldName.equals("world_blau") || worldName.equals("world_blau_nether");
        }

        return false;
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public void save() {
        saveConfig();
    }

    public void reseteventdaten() {
        config.set("event.started", false);
        config.set("event.paused", false);
        config.set("phase", PHASE_LOBBY);
        config.set("players", new java.util.LinkedHashMap<String, Object>());
        config.set("timer.time", 3600L);
        config.set("timer.total-seconds", 3600L);
        config.set("timer.forward", false);

        saveConfig();
    }

    public void beginBatch() {
        suppressSave = true;
    }

    public void endBatch() {
        suppressSave = false;
        saveConfig();
    }

    private Component lang(String path) {
        return game.getLanguageManager()
                .getComponent(path);
    }

    private void broadcast(Component message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
        }
    }
    private void sendJoinHintToPlayersWithoutTeam(
            java.util.List<Player> players
    ) {

        if (players.isEmpty()) {
            return;
        }

        for (Player player : players) {

            if (!player.isOnline()) {
                continue;
            }

            player.sendMessage(
                    net.kyori.adventure.text.minimessage.MiniMessage
                            .miniMessage()
                            .deserialize("""
                        <dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━</dark_gray>
                        <green><bold>MobArmyBattle wurde fortgesetzt.</bold></green>
                        <gray>Wenn du teilnehmen möchtest, wähle bitte ein Team.</gray>
                        <gray>Warte die Abstimmung ab und klicke danach erneut auf </gray><aqua><bold>START</bold></aqua><gray>.</gray>
                        <dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━</dark_gray>""")
            );

            game.getTeamSelectionGUI()
                    .openGUI(player);
        }
    }
}
