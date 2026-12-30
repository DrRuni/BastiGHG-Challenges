package runi.myddns.challenges.games.levelblock;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scheduler.BukkitTask;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.display.LobbyDisplayManager;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.respawn.GameRespawnDefinition;
import runi.myddns.challenges.core.respawn.RespawnManager;
import runi.myddns.challenges.core.timer.GameTimerDisplay;
import runi.myddns.challenges.core.timer.GameTimerManager;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.core.utils.GameColor;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.core.world.GameWorldSettingsManager;
import runi.myddns.challenges.core.language.LanguageManager;
import runi.myddns.challenges.games.levelblock.guis.GameSettingsGUI;
import runi.myddns.challenges.games.levelblock.listeners.*;
import runi.myddns.challenges.games.levelblock.managers.*;
import runi.myddns.challenges.games.levelblock.commands.LevelBlockCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.Collection;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class LevelBlockGame implements ChallengeGame, GameRespawnDefinition.BorderSource {

    private final ChallengeMain plugin;
    private final List<Listener> registeredListeners = new ArrayList<>();
    private final List<BukkitTask> gameTasks = new ArrayList<>();
    private final GameWorldSettingsManager worldSettingsManager;

    private final LobbyDisplayManager lobbyDisplayManager;
    private final BorderManager borderManager;
    private MoveListener moveListener;
    private BorderBlockListener borderBlockListener;
    private LevelBlockCommand levelBlockCommand;
    private final LevelBlockGameManager gameManager;
    private PlayerListener playerListener;
    private final GameTimerManager timerManager;
    private final GameTimerDisplay timerDisplayManager;
    private PortalListener portalListener;
    private final LanguageManager languageManager;
    private final GameSettingsGUI gameSettingsGUI;

    private boolean loaded = false;
    private boolean loading = false;

    public LevelBlockGame(ChallengeMain plugin) {
        this.plugin = plugin;
        this.lobbyDisplayManager = plugin.getLobbyDisplayManager();
        this.languageManager = plugin.getLanguageManager().forGroup(getId());
        this.borderManager = new BorderManager(this);
        this.gameManager = new LevelBlockGameManager(this, borderManager);
        this.timerManager = new GameTimerManager(plugin, getId(), borderManager.getDataManager()::getData, borderManager.getDataManager()::saveFile, () -> gameManager.isStarted() && !hasNoPlayers());
        this.timerDisplayManager = new GameTimerDisplay(plugin, timerManager, getId(), gameManager::isStarted, GameColor.LEVEL_BLOCK.getTimerColors());
        this.gameSettingsGUI = new GameSettingsGUI(plugin, this);
        this.worldSettingsManager = new GameWorldSettingsManager(plugin, getId(), List.of(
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
        gameSettingsGUI.open(player);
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

        runStep("loading.worlds",
                () -> plugin
                        .getGameWorldManager()
                        .loadGameWorlds(getId()),

                () -> runStep("loading.world-settings",
                        () -> {
                            worldSettingsManager.load();
                            worldSettingsManager.applyAll();
                        },

                        () -> runStep("loading.data",
                                () -> {

                                    borderManager
                                            .getDataManager()
                                            .load();

                                    timerManager.load();
                                },

                                () -> runStep("loading.overworld",
                                        () -> preloadWorld(
                                                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD,
                                                3
                                        ),

                                        () -> runStep("loading.nether",
                                                () -> preloadWorld(
                                                        GameWorldDefinition.LEVEL_BLOCK_NETHER,
                                                        2
                                                ),

                                                () -> runStep("loading.end",
                                                        () -> preloadWorld(
                                                                GameWorldDefinition.LEVEL_BLOCK_END,
                                                                2
                                                        ),

                                                        () -> runStep("loading.listeners",
                                                                this::registerListeners,

                                                                () -> runStep("loading.commands",
                                                                        this::registerCommands,

                                                                        () -> runStep("loading.border",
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

    private void registerListeners() {
        moveListener = new MoveListener(this);
        portalListener = new PortalListener(this);
        borderBlockListener = new BorderBlockListener(this);
        playerListener = new PlayerListener(this);

        registerListener(moveListener);
        registerListener(portalListener);
        registerListener(borderBlockListener);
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
    }

    private void runStep(String statusKey, Runnable action, Runnable next) {

        String status = languageManager.get(statusKey);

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

        RespawnManager.ensureRegistered(plugin);

        plugin.getGameStateManager()
                .setLoaded(true);

        timerManager.resume();
        timerDisplayManager.start();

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

        if (timerManager.isRunning()) {
            timerManager.pause();
        }

        timerDisplayManager.stop();
    }

    @Override
    public void unload() {
        if (!loaded) return;

        borderManager.stopRenderer();

        unregisterListeners();

        cancelGameTasks();

        timerManager.pause();
        timerDisplayManager.stop();

        moveListener = null;
        portalListener = null;
        borderBlockListener = null;
        playerListener = null;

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

        timerDisplayManager.clear(player);

        if (!hasOtherPlayers(player)) {
            timerManager.save();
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

    public boolean isLevelBlockWorld(World world) {

        if (world == null) return false;

        String name = world.getName();

        return name.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        ) || name.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_NETHER.worldName()
        ) || name.equalsIgnoreCase(
                GameWorldDefinition.LEVEL_BLOCK_END.worldName()
        );
    }

    public void resetPlayerData() {

        timerManager.pause();
        timerDisplayManager.clearAll();

        borderManager.getDataManager().resetAll();

        timerManager.load();
        timerManager.resume();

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

        timerManager.pause();
        timerDisplayManager.clearAll();

        borderManager.getDataManager().resetAll();

        timerManager.load();
        borderManager.getLineManager().reset();
        borderManager.getDisplayManager().refreshAll();
        borderManager.getLineManager().refreshAll();
    }

    @Override
    public boolean isBorderActive() {

        return isLoaded() && gameManager.isStarted();
    }

    @Override
    public Location borderCenter() {

        World world = Bukkit.getWorld(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        );

        return borderManager.getStartLocation(world);
    }

    @Override
    public String respawnRevision() {

        return borderManager.getDataManager()
                .getRespawnRevision();
    }

    @Override
    public Location bedSpawn(PlayerRespawnEvent event) {

        World world = Bukkit.getWorld(
                GameWorldDefinition.LEVEL_BLOCK_OVERWORLD.worldName()
        );

        if (world == null) return null;

        Location target = event.getRespawnLocation();

        Location stored =
                event.getPlayer().getRespawnLocation();

        if (stored != null && world.equals(stored.getWorld())) {

            Location top = BedRespawnListener.topOfBed(
                    this,
                    stored.getBlock(),
                    target
            );

            if (top != null) {
                return top;
            }
        }

        if (!event.isBedSpawn()
                || !world.equals(target.getWorld())) {

            return null;
        }

        return BedRespawnListener.nearBedSpawn(
                this,
                target,
                target
        );
    }

    @Override
    public GameWorldSettingsManager getWorldSettingsManager() { return worldSettingsManager;}
    public ChallengeMain getPlugin() { return plugin;}
    public BorderManager getBorderManager() { return borderManager;}
    public LevelBlockGameManager getLevelBlockGameManager() { return gameManager;}
    public GameTimerManager getTimerManager() { return timerManager;}
    public GameTimerDisplay getTimerDisplayManager() { return timerDisplayManager;}
    public LanguageManager getLanguageManager() { return languageManager;}
}
