package runi.myddns.challenges.games.levelblock;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.command.PluginCommand;
import org.bukkit.scheduler.BukkitTask;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.display.LobbyDisplayManager;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.timer.GameTimerManager;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.core.world.GameWorldSettingsManager;
import runi.myddns.challenges.core.language.LanguageManager;
import runi.myddns.challenges.games.levelblock.listeners.BorderBlockListener;
import runi.myddns.challenges.games.levelblock.listeners.PlayerListener;
import runi.myddns.challenges.games.levelblock.listeners.RespawnListener;
import runi.myddns.challenges.games.levelblock.listeners.PortalListener;
import runi.myddns.challenges.games.levelblock.managers.BorderManager;
import runi.myddns.challenges.games.levelblock.commands.LevelBlockCommand;
import runi.myddns.challenges.games.levelblock.listeners.MoveListener;
import runi.myddns.challenges.games.levelblock.managers.LevelBlockGameManager;
import runi.myddns.challenges.games.levelblock.managers.PortalManager;
import runi.myddns.challenges.games.levelblock.managers.TimerManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Collection;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class LevelBlockGame implements ChallengeGame {

    private final ChallengeMain plugin;
    private final GameWorldSettingsManager worldSettingsManager;
    private final LobbyDisplayManager lobbyDisplayManager;
    private final BorderManager borderManager;
    private MoveListener moveListener;
    private BorderBlockListener borderBlockListener;
    private LevelBlockCommand levelBlockCommand;
    private final LevelBlockGameManager gameManager;
    private PlayerListener playerListener;
    private RespawnListener respawnListener;
    private final GameTimerManager gameTimerManager;
    private final TimerManager timerManager;
    private PortalListener portalListener;
    private final PortalManager portalManager;
    private final LanguageManager languageManager;

    private boolean loaded;
    private boolean loading;
    private final List<BukkitTask> gameTasks = new ArrayList<>();

    public LevelBlockGame(ChallengeMain plugin) {
        this.plugin = plugin;
        this.lobbyDisplayManager = plugin.getLobbyDisplayManager();
        this.languageManager = plugin.getLanguageManager().forGroup(getId());
        this.borderManager = new BorderManager(this);
        this.portalManager = new PortalManager(this);
        this.gameManager = new LevelBlockGameManager(this, borderManager);
        this.gameTimerManager = new GameTimerManager(plugin, getId());
        this.timerManager = new TimerManager(this, gameTimerManager);

        this.worldSettingsManager =
                new GameWorldSettingsManager(
                        plugin,
                        getId(),
                        List.of(
                                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName(),
                                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName(),
                                GameWorldDefinition.LEVEL_BLOCK_END.worldName()
                        )
                );
    }

    @Override
    public String getId() {
        return "levelblock";
    }

    @Override
    public String getDisplayName() {
        return "LevelBlock";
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
                    "game-versions.levelblock",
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
        plugin.getWorldSettingsGUI().open(player);
    }

    @Override
    public void load() {
        if (loaded || loading) return;

        loading = true;

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(
                    player.getLocation(),
                    Sound.BLOCK_STONE_BUTTON_CLICK_ON,
                    0.35f,
                    0.7f
            );
        }

        lobbyDisplayManager.clearLoadConsole();

        lobbyDisplayManager.setLoadStatus(
                languageManager.get("loading.starting"),
                LOAD_RED
        );

        gameTasks.add(
                plugin.getServer()
                        .getScheduler()
                        .runTaskLater(
                                plugin,
                                this::runLoadSequence,
                                2L
                        )
        );
    }

    private void runLoadSequence() {

        runStep(
                languageManager.get("loading.worlds"),
                () -> plugin
                        .getGameWorldManager()
                        .loadGameWorlds(getId()),

                () -> runStep(
                        languageManager.get("loading.world-settings"),
                        () -> {
                            worldSettingsManager.load();
                            worldSettingsManager.applyAll();
                        },

                        () -> runStep(
                                languageManager.get("loading.data"),
                                () -> {

                                    borderManager
                                            .getDataManager()
                                            .load();

                                    gameTimerManager.load();
                                },

                                () -> runStep(
                                        languageManager.get("loading.overworld"),
                                        () -> preloadWorld(
                                                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD,
                                                3
                                        ),

                                        () -> runStep(
                                                languageManager.get("loading.nether"),
                                                () -> preloadWorld(
                                                        GameWorldDefinition.LEVEL_BLOCK_NETHER,
                                                        2
                                                ),

                                                () -> runStep(
                                                        languageManager.get("loading.end"),
                                                        () -> preloadWorld(
                                                                GameWorldDefinition.LEVEL_BLOCK_END,
                                                                2
                                                        ),

                                                        () -> runStep(
                                                                languageManager.get("loading.listeners"),
                                                                () -> {

                                                                    moveListener = new MoveListener(this);
                                                                    portalListener = new PortalListener(this, portalManager);
                                                                    borderBlockListener = new BorderBlockListener(this);
                                                                    playerListener = new PlayerListener(this);
                                                                    respawnListener = new RespawnListener(this);

                                                                    Bukkit.getPluginManager()
                                                                            .registerEvents(
                                                                                    moveListener,
                                                                                    plugin
                                                                            );

                                                                    Bukkit.getPluginManager()
                                                                            .registerEvents(
                                                                                    portalListener,
                                                                                    plugin
                                                                            );

                                                                    Bukkit.getPluginManager()
                                                                            .registerEvents(
                                                                                    borderBlockListener,
                                                                                    plugin
                                                                            );

                                                                    Bukkit.getPluginManager()
                                                                            .registerEvents(
                                                                                    playerListener,
                                                                                    plugin
                                                                            );

                                                                    Bukkit.getPluginManager()
                                                                            .registerEvents(
                                                                                    respawnListener,
                                                                                    plugin
                                                                            );
                                                                },

                                                                () -> runStep(
                                                                        languageManager.get("loading.commands"),
                                                                        () -> {

                                                                            levelBlockCommand =
                                                                                    new LevelBlockCommand(this);

                                                                            PluginCommand command =
                                                                                    plugin.getCommand(
                                                                                            "levelblock"
                                                                                    );

                                                                            if (command != null) {
                                                                                command.setExecutor(
                                                                                        levelBlockCommand
                                                                                );

                                                                                command.setTabCompleter(
                                                                                        levelBlockCommand
                                                                                );
                                                                            }
                                                                        },

                                                                        () -> runStep(
                                                                                languageManager.get("loading.border"),
                                                                                borderManager::startRenderer,
                                                                                this::finishLoading
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
        );
    }

    @Override
    public void shutdown() {
        gameTimerManager.pause();
        timerManager.stop();
    }

    @Override
    public void unload() {
        if (!loaded) return;

        borderManager.stopRenderer();

        if (moveListener != null) {
            HandlerList.unregisterAll(moveListener);
        }

        if (portalListener != null) {
            HandlerList.unregisterAll(portalListener);
        }

        if (borderBlockListener != null) {
            HandlerList.unregisterAll(borderBlockListener);
        }

        if (playerListener != null) {
            HandlerList.unregisterAll(playerListener);
        }

        if (respawnListener != null) {
            HandlerList.unregisterAll(respawnListener);
        }

        for (BukkitTask task : gameTasks) {
            task.cancel();
        }

        gameTasks.clear();

        gameTimerManager.pause();
        timerManager.stop();

        moveListener = null;
        portalListener = null;
        borderBlockListener = null;
        playerListener = null;
        respawnListener = null;

        PluginCommand command =
                plugin.getCommand("levelblock");

        if (command != null) {
            command.setExecutor(null);
            command.setTabCompleter(null);
        }

        levelBlockCommand = null;

        loading = false;
        loaded = false;

        plugin.getGameStateManager()
                .setStarted(false);

        plugin.getGameStateManager()
                .setLoaded(false);

        lobbyDisplayManager.setLoadUnloaded(
                getDisplayName()
        );
    }

    private void preloadWorld(
            GameWorldDefinition definition,
            int radius
    ) {

        World world =
                plugin.getGameWorldManager()
                        .loadWorld(definition);

        if (world == null) {
            throw new IllegalStateException(
                    "World could not be loaded: "
                            + definition.worldName()
            );
        }

        int centerX =
                world.getSpawnLocation()
                        .getBlockX() >> 4;

        int centerZ =
                world.getSpawnLocation()
                        .getBlockZ() >> 4;

        for (int x = -radius; x <= radius; x++) {

            for (int z = -radius; z <= radius; z++) {

                world.getChunkAt(
                        centerX + x,
                        centerZ + z
                ).load();
            }
        }
    }

    private void runStep(
            String status,
            Runnable action,
            Runnable next
    ) {

        lobbyDisplayManager.addLoadConsoleLine(
                status
        );

        try {

            action.run();

            for (Player player : Bukkit.getOnlinePlayers()) {

                player.playSound(
                        player.getLocation(),
                        Sound.BLOCK_STONE_BUTTON_CLICK_OFF,
                        0.25f,
                        1.2f
                );
            }

        } catch (Exception ex) {

            loading = false;

            lobbyDisplayManager.setLoadStatus(
                    languageManager.get(
                            "loading.error",
                            "status",
                            status
                    ),
                    BRIGHT_RED
            );

            plugin.getLogger().log(
                    java.util.logging.Level.SEVERE,
                    "Error while loading LevelBlock: " + status,
                    ex
            );

            return;
        }

        gameTasks.add(
                plugin.getServer()
                        .getScheduler()
                        .runTaskLater(
                                plugin,
                                next,
                                15L
                        )
        );
    }

    private void finishLoading() {

        loaded = true;
        loading = false;

        plugin.getGameStateManager()
                .setLoaded(true);

        timerManager.start();

        lobbyDisplayManager.setLoadReady(
                getDisplayName()
        );

        lobbyDisplayManager.sendGameInfoHint(
                this
        );

        for (Player player : Bukkit.getOnlinePlayers()) {

            player.playSound(
                    player.getLocation(),
                    Sound.BLOCK_NOTE_BLOCK_PLING,
                    0.6f,
                    1.4f
            );
        }

        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_GOLDEN_LIME + "  ═══════════════  LevelBlock - " + getDisplayVersion() + " ═══════════════" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_GOLDEN_LIME + "                          loaded" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage("");
    }

    @Override
    public void startPlayers(
            Collection<? extends Player> players
    ) {

        if (!loaded) return;

        for (Player player : players) {
            joinActiveGame(player);
        }
    }

    @Override
    public void joinActiveGame(Player player) {

        World world =
                plugin.getGameWorldManager()
                        .loadWorld(
                                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD
                        );

        if (world == null) {

            plugin.getLogger().warning(
                    "LevelBlock world could not be loaded."
            );

            return;
        }

        Location targetLocation =
                plugin.getPlayerGameDataManager()
                        .getSavedLocation(
                                player.getUniqueId(),
                                getId()
                        );

        if (targetLocation == null) {

            targetLocation =
                    borderManager
                            .getDataManager()
                            .getStartLocation(
                                    world
                            );
        }

        if (targetLocation == null) {

            targetLocation =
                    world.getSpawnLocation();
        }

        if (player.teleport(targetLocation)) {
            player.setGameMode(GameMode.SURVIVAL);

            if (playerListener != null) {
                playerListener.showWelcomeSequence(player);
            }
        }

        if (gameManager.isStarted()) {
            gameTimerManager.resume();
        }

        gameTasks.add(
                plugin.getServer()
                        .getScheduler()
                        .runTaskLater(
                                plugin,
                                () -> {

                                    borderManager
                                            .getDisplayManager()
                                            .updatePlayerView(
                                                    player,
                                                    player.getLocation()
                                            );

                                    borderManager
                                            .getLineManager()
                                            .updatePlayerView(
                                                    player
                                            );
                                },
                                1L
                        )
        );
    }

    @Override
    public void leavePlayer(Player player) {

        if (player == null) return;

        borderManager.removePlayerView(player);

        timerManager.clear(player);

        if (!hasOtherPlayers(player)) {
            gameTimerManager.pause();
        }
    }

    @Override
    public boolean hasNoPlayers() {

        return !hasPlayersInWorld(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD
        )
                && !hasPlayersInWorld(
                GameWorldDefinition.LEVEL_BLOCK_NETHER
        )
                && !hasPlayersInWorld(
                GameWorldDefinition.LEVEL_BLOCK_END
        );
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean hasPlayersInWorld(
            GameWorldDefinition definition
    ) {

        World world =
                Bukkit.getWorld(
                        definition.worldName()
                );

        return world != null
                && !world.getPlayers().isEmpty();
    }

    @Override
    public boolean hasOtherPlayers(
            Player ignoredPlayer
    ) {

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (player.equals(ignoredPlayer)) {
                continue;
            }

            if (isLevelBlockPlayer(player)) {
                return true;
            }
        }

        return false;
    }

    public boolean isLevelBlockPlayer(
            Player player
    ) {

        if (player == null) return false;

        String worldName =
                player.getWorld()
                        .getName();

        return worldName.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        )
                || worldName.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName()
        )
                || worldName.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_END.worldName()
        );
    }


    public void resetPlayerData() {

        borderManager.getDataManager().resetAll();

        gameTimerManager.reset();
        timerManager.clearAll();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isLevelBlockPlayer(player)) continue;

            plugin.getNightVisionManager().clearTracking(player);
            plugin.getPlayerGameDataManager().clearPlayerState(player);
            worldSettingsManager.applyPlayerSettings(player);
            player.updateInventory();
        }

        plugin.getPlayerGameDataManager().resetGamePlayerData(getId());
        plugin.getPlayerGameDataManager().clearSavedLocations(getId());
        borderManager.getLineManager().reset();
        borderManager.getDisplayManager().refreshAll();
        borderManager.getLineManager().refreshAll();
    }

    public void resetWorldData() {

        borderManager.getDataManager().resetAll();
        gameTimerManager.reset();
        timerManager.clearAll();
        borderManager.getLineManager().reset();
        borderManager.getDisplayManager().refreshAll();
        borderManager.getLineManager().refreshAll();
        portalManager.clearPortalWorldData();
    }

    @Override
    public boolean canUnload() {
        return hasNoPlayers();
    }

    @Override
    public GameWorldSettingsManager getWorldSettingsManager() {
        return worldSettingsManager;
    }
    public ChallengeMain getPlugin() {
        return plugin;
    }
    public BorderManager getBorderManager() {
        return borderManager;
    }
    public LevelBlockGameManager getLevelBlockGameManager() {
        return gameManager;
    }
    public GameTimerManager getTimerManager() {
        return gameTimerManager;
    }
    public TimerManager getTimerDisplayManager() {
        return timerManager;
    }
    public LanguageManager getLanguageManager() {
        return languageManager;
    }
}