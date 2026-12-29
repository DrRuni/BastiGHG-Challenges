package runi.myddns.challenges.games.levelborder;

import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.files.PluginFileManager;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.respawn.GameRespawnDefinition;
import runi.myddns.challenges.core.respawn.RespawnManager;
import runi.myddns.challenges.core.language.LanguageManager;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.core.world.GameWorldSettingsManager;
import runi.myddns.challenges.core.timer.GameTimerManager;
import runi.myddns.challenges.core.timer.GameTimerDisplay;
import runi.myddns.challenges.core.utils.GameColor;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.games.levelborder.commands.LevelBorderCommand;
import runi.myddns.challenges.games.levelborder.commands.ScoreboardCommand;
import runi.myddns.challenges.games.levelborder.gui.GameSettingsGUI;
import runi.myddns.challenges.games.levelborder.listeners.PlayerListener;
import runi.myddns.challenges.games.levelborder.listeners.PortalListener;
import runi.myddns.challenges.games.levelborder.managers.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class LevelBorderGame implements ChallengeGame, GameRespawnDefinition.BorderSource {

    private final ChallengeMain plugin;
    private final List<Listener> registeredListeners = new ArrayList<>();
    private final List<BukkitTask> gameTasks = new ArrayList<>();
    private final GameWorldSettingsManager worldSettingsManager;

    private final LanguageManager languageManager;
    private FileConfiguration config;
    private BorderDataManager dataManager;
    private LevelBorderManager borderManager;
    private ScoreboardManager scoreboardManager;
    private GameTimerManager timerManager;
    private GameTimerDisplay timerDisplayManager;
    private MobSpawnManager mobSpawnManager;
    private PlayerListener playerListener;
    private final GameSettingsGUI gameSettingsGUI;

    private boolean loaded = false;
    private boolean loading = false;

    public LevelBorderGame(ChallengeMain plugin) {
        this.plugin = plugin;
        this.languageManager = plugin.getLanguageManager().forGroup(getId());
        this.gameSettingsGUI = new GameSettingsGUI(plugin, this);
        this.worldSettingsManager =
                new GameWorldSettingsManager(plugin, getId(), List.of(
                        GameWorldDefinition.LEVEL_BORDER_OVERWORLD.worldName(),
                        GameWorldDefinition.LEVEL_BORDER_NETHER.worldName(),
                        GameWorldDefinition.LEVEL_BORDER_END.worldName()));
    }

    @Override
    public String getId() {
        return "levelborder";
    }

    @Override
    public String getDisplayName() {
        return "LevelBorder";
    }

    public String getDisplayVersion() {
        try (var stream = plugin.getResource("plugin.yml")) {
            if (stream == null) return "V????";

            var config = org.bukkit.configuration.file.YamlConfiguration
                    .loadConfiguration(
                            new java.io.InputStreamReader(
                                    stream,
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    );

            return "V" + config.getString(
                    "game-versions.levelborder",
                    "????"
            );
        } catch (java.io.IOException e) {
            return "V????";
        }
    }

    @Override
    public boolean isLoading() {
        return loading;
    }

    @Override
    public boolean isLoaded() {
        return loaded;
    }

    @Override
    public void openSettings(Player player) {
        gameSettingsGUI.open(player);
    }

    @Override
    public void load() {
        if (loaded || loading) return;

        loading = true;

        plugin.getLobbyDisplayManager().clearLoadConsole();
        plugin.getLobbyDisplayManager().setLoadStatus(
                languageManager.get("loading.starting"),
                0xC47A6B
        );
        gameTasks.add(
                plugin.getServer().getScheduler().runTaskLater(
                        plugin,
                        this::runLoadSequence,
                        2L
                )
        );
    }

    private void runLoadSequence() {
        runStep("loading.worlds",
                () -> {
                    loadConfig();

                    plugin.getGameWorldManager().loadGameWorlds(getId());
                    worldSettingsManager.load();
                    worldSettingsManager.applyAll();

                    World world = Bukkit.getWorld(
                            GameWorldDefinition.LEVEL_BORDER_OVERWORLD.worldName()
                    );

                    if (world != null) {
                        plugin.getGameWorldManager().preloadSpawnChunks(world, 3);
                    }
                },
                () -> runStep("loading.managers",
                        this::initializeManagers,
                        () -> runStep("loading.listeners",
                                this::registerListeners,
                                () -> runStep("loading.commands",
                                        this::registerCommands,
                                        () -> runStep("loading.prepare",
                                                () -> {
                                                    scoreboardManager.startUpdater();
                                                    mobSpawnManager.start();
                                                },
                                                this::finishLoading
                                        )
                                )
                        )
                )
        );
    }

    private void loadConfig() {
        File configFile = new File(
                plugin.getDataFolder(),
                "games/levelborder/config.yml"
        );

        config = YamlConfiguration.loadConfiguration(configFile);
    }

    private void initializeManagers() {

        dataManager = new BorderDataManager(this);

        scoreboardManager = new ScoreboardManager(
                this,
                dataManager
        );

        borderManager = new LevelBorderManager(
                this,
                dataManager
        );

        mobSpawnManager = new MobSpawnManager(
                this,
                dataManager,
                borderManager
        );

        timerManager = new GameTimerManager(
                plugin,
                getId(),
                dataManager::getData,
                dataManager::save,
                () -> dataManager.isActive() && !hasNoPlayers()
        );

        timerDisplayManager = new GameTimerDisplay(
                plugin,
                timerManager,
                getId(),
                dataManager::isActive,
                GameColor.LEVEL_BORDER.getTimerColors()
        );

        timerManager.load();
    }

    private void registerListeners() {
        registerListener(new PortalListener(this, borderManager));
        playerListener = new PlayerListener(this, borderManager, scoreboardManager);
        registerListener(playerListener);
        registerListener(gameSettingsGUI);
    }

    private void registerListener(Listener listener) {
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        registeredListeners.add(listener);
    }

    private void unregisterListeners() {
        for (Listener listener : registeredListeners) {
            HandlerList.unregisterAll(listener);
        }
        registeredListeners.clear();
    }

    private void registerCommands() {

        LevelBorderCommand levelBorderCommand =
                new LevelBorderCommand(
                        this,
                        borderManager,
                        scoreboardManager
                );

        var levelBorderCmd = plugin.getCommand("levelborder");

        if (levelBorderCmd != null) {
            levelBorderCmd.setExecutor(levelBorderCommand);
            levelBorderCmd.setTabCompleter(levelBorderCommand);
        }

        ScoreboardCommand scoreboardCommand =
                new ScoreboardCommand(this, scoreboardManager);

        var lbscoreCmd = plugin.getCommand("lbscore");

        if (lbscoreCmd != null) {
            lbscoreCmd.setExecutor(scoreboardCommand);
            lbscoreCmd.setTabCompleter(scoreboardCommand);
        }
    }

    private void runStep(String statusKey, Runnable action, Runnable next) {

        String status = languageManager.get(statusKey);
        plugin.getLobbyDisplayManager().addLoadConsoleLine(status);

        try {
            action.run();

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(player.getLocation(), Sound.BLOCK_STONE_BUTTON_CLICK_OFF, 0.25f, 1.2f);
            }

        } catch (Exception ex) {
            loading = false;
            plugin.getLobbyDisplayManager().setLoadStatus(
                    languageManager.get(
                            "loading.error",
                            "status",
                            status
                    ),
                    0xFF3333
            );

            plugin.getLogger().log(
                    java.util.logging.Level.SEVERE,
                    "Error while loading LevelBorder: " + status,
                    ex
            );
            return;
        }

        gameTasks.add(
                plugin.getServer().getScheduler().runTaskLater(
                        plugin,
                        next,
                        15L
                )
        );
    }

    private void finishLoading() {
        loaded = true;
        RespawnManager.ensureRegistered(plugin);
        loading = false;
        plugin.getGameStateManager().setLoaded(true);
        timerManager.resume();
        timerDisplayManager.start();
        plugin.getLobbyDisplayManager().setLoadReady(getDisplayName());
        plugin.getLobbyDisplayManager().sendGameInfoHint(this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.4f);
        }

        var console = Bukkit.getConsoleSender();

        String banner = "  ═══════════════  " + getDisplayName()
                + " - " + getDisplayVersion() + " ═══════════════";

        console.sendMessage("");
        console.sendMessage(ConsoleColor.DARK_GOLDEN_LIME + banner + ConsoleColor.RESET);
        console.sendMessage(ConsoleColor.DARK_GOLDEN_LIME
                + " ".repeat((banner.length() - 6) / 2)
                + "loaded" + ConsoleColor.RESET);
        console.sendMessage("");
    }

    @Override
    public void shutdown() {

        if (timerManager != null && timerManager.isRunning()) {
            timerManager.pause();
        }

        if (timerDisplayManager != null) {
            timerDisplayManager.stop();
        }
    }

    @Override
    public void unload() {
        if (!loaded) return;

        if (mobSpawnManager != null) mobSpawnManager.stop();

        if (timerManager != null && timerManager.isRunning()) {
            timerManager.pause();
        }

        if (timerDisplayManager != null) {
            timerDisplayManager.stop();
        }

        if (scoreboardManager != null) {
            scoreboardManager.stopUpdater();
            scoreboardManager.reset();
        }

        unregisterListeners();

        cancelGameTasks();

        var levelBorderCmd = plugin.getCommand("levelborder");

        if (levelBorderCmd != null) {
            levelBorderCmd.setExecutor(null);
            levelBorderCmd.setTabCompleter(null);
        }

        var lbscoreCmd = plugin.getCommand("lbscore");

        if (lbscoreCmd != null) {
            lbscoreCmd.setExecutor(null);
            lbscoreCmd.setTabCompleter(null);
        }

        plugin.getGameWorldManager().unloadGameWorlds(getId(), true);

        mobSpawnManager = null;
        timerDisplayManager = null;
        timerManager = null;
        scoreboardManager = null;
        borderManager = null;
        dataManager = null;

        loaded = false;
        loading = false;

        plugin.getGameStateManager().setLoaded(false);
        plugin.getGameStateManager().setStarted(false);
        plugin.getLobbyDisplayManager().setLoadUnloaded(getDisplayName());

        plugin.getLogger().info(
                "LevelBorder unloaded."
        );
    }

    private void cancelGameTasks() {
        for (BukkitTask task : gameTasks) {
            task.cancel();
        }
        gameTasks.clear();
    }

    @Override
    public boolean canUnload() {
        return hasNoPlayers();
    }

    @Override
    public void startPlayers(Collection<? extends Player> players) {
        if (!loaded) return;

        for (Player player : players) {
            joinActiveGame(player);
        }
    }

    @Override
    public void joinActiveGame(Player player) {
        if (!loaded || player == null) return;

        World world = Bukkit.getWorld(
                GameWorldDefinition.LEVEL_BORDER_OVERWORLD.worldName()
        );

        if (world == null) return;

        Location targetLocation =
                plugin.getPlayerGameDataManager()
                        .getSavedLocation(
                                player.getUniqueId(),
                                getId()
                        );

        if (targetLocation == null) {
            targetLocation = world.getSpawnLocation();
        }

        if (player.teleport(targetLocation)) {
            player.setGameMode(GameMode.SURVIVAL);

            dataManager.registerPlayer(player);
            scoreboardManager.addPlayer(player);

            if (playerListener != null) {
                playerListener.showWelcomeSequence(player);
            }
        }
    }

    @Override
    public void leavePlayer(Player player) {

        if (player == null) return;

        scoreboardManager.removePlayer(player);

        if (timerDisplayManager != null) {
            timerDisplayManager.clear(player);
        }

        if (timerManager != null && !hasOtherPlayers(player)) {
            timerManager.save();
        }
    }

    @Override
    public boolean hasNoPlayers() {

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isLevelBorderPlayer(player)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public boolean hasOtherPlayers(Player ignoredPlayer) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.equals(ignoredPlayer)) continue;
            if (isLevelBorderPlayer(player)) return true;
        }

        return false;
    }

    public boolean isLevelBorderPlayer(Player player) {
        return plugin.getGameWorldManager().isGamePlayer(player, getId());
    }

    public boolean isLevelBorderWorld(World world) {
        return plugin.getGameWorldManager().isGameWorld(world, getId());
    }

    private void restoreDefaultGameData() {

        boolean success = new PluginFileManager(plugin)
                .resetFileToDefault("games/levelborder/gamedata.yml", false);

        if (!success) {
            throw new IllegalStateException("LevelBorder gamedata.yml could not be reset.");
        }

        dataManager.reload();
    }

    public void resetPlayerData() {

        timerManager.save();

        if (!new PluginFileManager(plugin).backupFile(
                "games/levelborder/gamedata.yml")) {
            throw new IllegalStateException("LevelBorder backup failed.");
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isLevelBorderPlayer(player)) continue;
            plugin.getPlayerGameDataManager().clearPlayerState(player);
            plugin.getNightVisionManager().clearTracking(player);
            worldSettingsManager.applyPlayerSettings(player);
            player.updateInventory();
        }

        plugin.getPlayerGameDataManager().resetGamePlayerData(getId());
        plugin.getPlayerGameDataManager().clearSavedLocations(getId());
        scoreboardManager.reset();
        borderManager.resetBorder(null);

        timerManager.pause();
        timerDisplayManager.clearAll();

        restoreDefaultGameData();

        timerManager.load();
        timerManager.resume();
    }

    public void resetWorldData() {

        timerManager.save();

        if (!new PluginFileManager(plugin).backupFile(
                "games/levelborder/gamedata.yml")) {
            throw new IllegalStateException("LevelBorder backup failed.");
        }

        scoreboardManager.reset();
        borderManager.resetBorder(null);
        timerManager.reset();
        restoreDefaultGameData();
    }

    @Override
    public boolean isBorderActive() {

        return isLoaded()
                && dataManager != null
                && dataManager.isActive();
    }

    @Override
    public Location borderCenter() {

        return dataManager == null
                ? null
                : dataManager.getCenter();
    }

    @Override
    public String respawnRevision() {

        return dataManager == null
                ? null
                : dataManager.getRespawnRevision();
    }

    @Override
    public GameWorldSettingsManager getWorldSettingsManager() {
        return worldSettingsManager;
    }

    public FileConfiguration getConfig() {return config;}
    public ChallengeMain getPlugin() {return plugin;}
    public LanguageManager getLanguageManager() {return languageManager;}
    public GameTimerManager getTimerManager() { return timerManager;}
    public GameTimerDisplay getTimerDisplayManager() { return timerDisplayManager;}
}
