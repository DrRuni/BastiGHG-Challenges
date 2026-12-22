package runi.myddns.challenges.games.chunkrandomizer;

import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.language.LanguageManager;
import runi.myddns.challenges.core.timer.GameTimerDisplay;
import runi.myddns.challenges.core.timer.GameTimerManager;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.core.world.GameWorldSettingsManager;
import runi.myddns.challenges.games.chunkrandomizer.commands.ChunkRandomizerCommand;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.DifficultyManager;
import runi.myddns.challenges.games.chunkrandomizer.guis.DifficultySettingsGUI;
import runi.myddns.challenges.games.chunkrandomizer.guis.GameSettingsGUI;
import runi.myddns.challenges.games.chunkrandomizer.guis.MobExclusionGUI;
import runi.myddns.challenges.games.chunkrandomizer.listeners.PlayerListener;
import runi.myddns.challenges.games.chunkrandomizer.listeners.PortalListener;
import runi.myddns.challenges.games.chunkrandomizer.managers.*;

import static runi.myddns.challenges.core.utils.DisplayColor.CR_TIMER_COLORS;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;

public class ChunkRandomizerGame implements ChallengeGame {

    private final ChallengeMain plugin;
    private final List<Listener> registeredListeners = new ArrayList<>();
    private final List<BukkitTask> gameTasks = new ArrayList<>();
    private final GameWorldSettingsManager worldSettingsManager;

    private final ChallengeManager randomizerManager;
    private final DataManager dataManager;
    private final GameTimerManager timerManager;
    private final GameTimerDisplay timerDisplayManager;
    private final MobManager mobManager;
    private PlayerListener playerListener;
    private PortalListener portalListener;
    private final DifficultySettingsGUI difficultySettingsGUI;
    private final GameSettingsGUI gameSettingsGUI;
    private final GameSettingsManager gameSettingsManager;
    private final DifficultyManager difficultyManager;
    private final MobExclusionGUI mobExclusionGUI;
    private final LanguageManager languageManager;

    private final BorderManager borderManager;
    private final StartManager startManager;

    private boolean loaded = false;
    private boolean loading = false;

    public ChunkRandomizerGame(ChallengeMain plugin) {
        this.plugin = plugin;
        this.languageManager = plugin.getLanguageManager().forGroup(getId());
        this.borderManager = new BorderManager();
        this.startManager = new StartManager(plugin, borderManager);
        this.dataManager = new DataManager(plugin);
        this.gameSettingsManager = new GameSettingsManager(plugin);
        this.difficultyManager = new DifficultyManager(gameSettingsManager, dataManager);
        this.mobExclusionGUI = new MobExclusionGUI(this);
        this.mobManager = new MobManager(plugin, startManager, dataManager, difficultyManager, this::onChallengeMobDefeated);
        this.timerManager = new GameTimerManager(plugin, getId(), dataManager::getData, dataManager::save);
        this.timerDisplayManager = new GameTimerDisplay(plugin, timerManager, getId(), startManager::isStarted, CR_TIMER_COLORS);
        this.randomizerManager = new ChallengeManager(plugin, borderManager, startManager, dataManager, this::startNextChunk);
        this.difficultySettingsGUI = new DifficultySettingsGUI(this);
        this.gameSettingsGUI = new GameSettingsGUI(this);
        this.worldSettingsManager =
                new GameWorldSettingsManager(plugin, getId(), List.of(
                        GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName(),
                        GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName(),
                        GameWorldDefinition.CHUNK_RANDOMIZER_END.worldName()
                ));
    }

    @Override
    public String getId() {
        return "chunkrandomizer";
    }

    @Override
    public String getDisplayName() {
        return "ChunkRandomizer";
    }

    public String getDisplayVersion() {
        try (var stream = plugin.getResource("plugin.yml")) {
            if (stream == null) return "V????";

            var config = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)
            );

            return "V" + config.getString(
                    "game-versions.chunkrandomizer",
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

        plugin.getLobbyDisplayManager().clearLoadConsole();
        plugin.getLobbyDisplayManager().setLoadStatus(
                "ChunkRandomizer wird geladen ...",
                0xFF8800
        );

        gameTasks.clear();
        gameTasks.add(
                Bukkit.getScheduler().runTaskLater(
                        plugin,
                        this::runLoadSequence,
                        2L
                )
        );
    }

    private void runLoadSequence() {

        runStep(
                "Welten laden",
                () -> {
                    plugin.getGameWorldManager().loadGameWorlds(getId());

                    for (GameWorldDefinition definition :
                            plugin.getGameWorldManager().getDefinitions(getId())) {

                        if (Bukkit.getWorld(definition.worldName()) == null) {
                            throw new IllegalStateException(
                                    "Welt konnte nicht geladen werden: "
                                            + definition.worldName()
                            );
                        }
                    }
                },

                () -> runStep(
                        "Spieleinstellungen laden",
                        () -> {
                            worldSettingsManager.load();
                            worldSettingsManager.applyAll();
                            gameSettingsManager.load();
                        },

                        () -> runStep(
                                "Spieldaten laden",
                                () -> {
                                    dataManager.load();
                                    timerManager.load();
                                },

                                () -> runStep(
                                        "Overworld vorbereiten",
                                        () -> preloadWorld(
                                                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD,
                                                3
                                        ),

                                        () -> runStep(
                                                "Nether vorbereiten",
                                                () -> preloadWorld(
                                                        GameWorldDefinition.CHUNK_RANDOMIZER_NETHER,
                                                        2
                                                ),

                                                () -> runStep(
                                                        "End vorbereiten",
                                                        () -> preloadWorld(
                                                                GameWorldDefinition.CHUNK_RANDOMIZER_END,
                                                                2
                                                        ),

                                                        () -> runStep(
                                                                "Event wiederherstellen",
                                                                () -> {
                                                                    borderManager.resetLoadedBorders();

                                                                    if (startManager.restore(dataManager)) {
                                                                        restoreChallengeState();
                                                                        timerManager.resume();
                                                                        timerDisplayManager.start();
                                                                    }
                                                                },

                                                                () -> runStep(
                                                                        "ChunkRandomizer: Listener registrieren",
                                                                        () -> {
                                                                            registerListeners();
                                                                            registerCommands();
                                                                        },
                                                                        this::finishLoading
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
        );
    }

    private void restoreChallengeState() {
        if (borderManager.isActive() && !mobManager.restoreMob()) {
            plugin.getLogger().warning(
                    "ChunkRandomizer: Challenge-Mob konnte nicht wiederhergestellt werden!"
            );
        }
    }

    private void preloadWorld(
            GameWorldDefinition definition,
            int radius
    ) {
        World world = plugin.getGameWorldManager().loadWorld(definition);

        if (world == null) {
            throw new IllegalStateException(
                    "Welt konnte nicht geladen werden: "
                            + definition.worldName()
            );
        }

        int centerX = world.getSpawnLocation().getBlockX() >> 4;
        int centerZ = world.getSpawnLocation().getBlockZ() >> 4;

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
        registerListener(randomizerManager);
        registerListener(mobManager);
        registerListener(gameSettingsGUI);
        registerListener(difficultySettingsGUI);
        registerListener(mobExclusionGUI);
        playerListener = new PlayerListener(this);
        registerListener(playerListener);
        portalListener = new PortalListener(this);
        registerListener(portalListener);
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
        var command = plugin.getCommand("chunkrandomizer");

        if (command != null) {
            ChunkRandomizerCommand executor =
                    new ChunkRandomizerCommand(plugin, this);

            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
    }

    private void runStep(
            String status,
            Runnable action,
            Runnable next
    ) {
        plugin.getLobbyDisplayManager().addLoadConsoleLine(status);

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

            plugin.getLobbyDisplayManager().setLoadStatus(
                    "ChunkRandomizer: Ladefehler",
                    0xFF3333
            );

            plugin.getLogger().log(
                    Level.SEVERE,
                    "ChunkRandomizer Ladefehler: " + status,
                    ex
            );

            shutdown();

            plugin.getGameWorldManager().unloadGameWorlds(
                    getId(),
                    true
            );
            return;
        }

        gameTasks.clear();
        gameTasks.add(
                Bukkit.getScheduler().runTaskLater(
                        plugin,
                        next,
                        15L
                )
        );
    }

    private void finishLoading() {
        gameTasks.clear();

        loaded = true;
        loading = false;

        plugin.getGameStateManager().setLoaded(true);

        plugin.getLobbyDisplayManager().setLoadReady(
                getDisplayName()
        );

        plugin.getLobbyDisplayManager().sendGameInfoHint(this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(
                    player.getLocation(),
                    Sound.BLOCK_NOTE_BLOCK_PLING,
                    0.6f,
                    1.4f
            );
        }

        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(
                ConsoleColor.DARK_GOLDEN_LIME
                        + "  ═══════════════  ChunkRandomizer - "
                        + getDisplayVersion()
                        + " ═══════════════"
                        + ConsoleColor.RESET
        );
        Bukkit.getConsoleSender().sendMessage(
                ConsoleColor.DARK_GOLDEN_LIME
                        + "                          loaded"
                        + ConsoleColor.RESET
        );
        Bukkit.getConsoleSender().sendMessage("");
    }

    @Override
    public void shutdown() {
        timerDisplayManager.stop();
        timerManager.pause();
        startManager.stop();
        mobManager.shutdown();

        unregisterListeners();
        playerListener = null;
        portalListener = null;

        randomizerManager.reset();
    }

    @Override
    public void unload() {
        if (!loaded && !loading) return;
        if (!canUnload()) return;

        cancelGameTasks();

        shutdown();

        var command = plugin.getCommand("chunkrandomizer");

        if (command != null) {
            command.setExecutor(null);
            command.setTabCompleter(null);
        }

        plugin.getGameWorldManager().unloadGameWorlds(
                getId(),
                true
        );

        loaded = false;
        loading = false;

        plugin.getGameStateManager().setLoaded(false);
        plugin.getGameStateManager().setStarted(false);

        plugin.getLobbyDisplayManager().setLoadUnloaded(
                getDisplayName()
        );

        plugin.getLogger().info("ChunkRandomizer unloaded.");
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
                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName()
        );

        if (world == null) return;

        Location targetLocation =
                plugin.getPlayerGameDataManager()
                        .getSavedLocation(
                                player.getUniqueId(),
                                getId()
                        );

        if (targetLocation == null
                || targetLocation.getWorld() == null
                || !plugin.getGameWorldManager().isGameWorld(
                targetLocation.getWorld(),
                getId()
        )) {

            targetLocation = world.getSpawnLocation();
        }

        if (player.teleport(targetLocation)) {
            player.setGameMode(GameMode.SURVIVAL);

            if (playerListener != null) {
                playerListener.showWelcomeSequence(player);
            }
        }
    }

    @Override
    public void leavePlayer(Player player) {
        timerDisplayManager.clear(player);
    }

    @Override
    public boolean hasNoPlayers() {
        return Bukkit.getOnlinePlayers().stream()
                .noneMatch(player ->
                        plugin.getGameWorldManager()
                                .isGamePlayer(player, getId())
                );
    }

    @Override
    public boolean hasOtherPlayers(Player ignoredPlayer) {
        return Bukkit.getOnlinePlayers().stream()
                .anyMatch(player ->
                        !player.equals(ignoredPlayer)
                                && plugin.getGameWorldManager()
                                .isGamePlayer(player, getId())
                );
    }

    @SuppressWarnings("UnusedReturnValue")
    public boolean startChallenge(Player initiator) {

        if (!loaded || initiator == null) return false;

        if (dataManager.isStarted()) {
            initiator.sendMessage(
                    "§cChunkRandomizer wurde bereits gestartet!"
            );
            return false;
        }

        Location location = initiator.getLocation();

        boolean started = startManager.start(initiator);

        if (started) {

            dataManager.saveGameStart(location);
            dataManager.saveBorder(location);
            Location preparedSpawn = mobManager.prepareSpawnLocation(location);
            randomizerManager.processChunk(location);

            if (!mobManager.spawnMob(location, preparedSpawn)) {

                borderManager.removeBorder();

                dataManager.getData().set("border.active", false);
                dataManager.save();

                plugin.getLogger().warning(
                        "ChunkRandomizer: Start-Mob konnte nicht gespawnt werden."
                );
            }

            timerManager.resume();
            timerDisplayManager.start();
        }

        return started;
    }

    public void resetGameData() {
        resetGameData(true);
    }

    public void resetGameDataKeepingChunks() {
        resetGameData(false);
    }

    private void resetGameData(boolean resetChunks) {

        timerDisplayManager.stop();
        timerManager.pause();

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (plugin.getGameWorldManager()
                    .isGamePlayer(player, getId())) {

                plugin.getNightVisionManager().clearTracking(player);
                plugin.getPlayerGameDataManager().clearPlayerState(player);
                worldSettingsManager.applyPlayerSettings(player);
                player.updateInventory();
            }
        }

        mobManager.reset();
        startManager.stop();
        randomizerManager.reset();
        if (resetChunks) {
            dataManager.reset();
        } else {
            dataManager.resetProgress();
        }
        plugin.getPlayerGameDataManager().resetGamePlayerData(getId());
        timerManager.load();
        plugin.getLogger().info(
                resetChunks
                        ? "ChunkRandomizer: GameData vollständig zurückgesetzt."
                        : "ChunkRandomizer: GameData zurückgesetzt, Chunks erhalten."
        );
    }

    private void onChallengeMobDefeated() {

        if (!startManager.isStarted()) return;

        borderManager.removeBorder();
        dataManager.getData().set("border.active", false);
        dataManager.save();

        plugin.getLogger().info(
                "ChunkRandomizer: Mob besiegt - WorldBorder freigegeben."
        );
    }

    public void onPortalArrival(Player player) {

        if (!isLoaded()) return;
        if (!startManager.isStarted()) return;
        if (!dataManager.isStarted()) return;

        Location arrival = player.getLocation();

        if (borderManager.isActive()) {

            borderManager.activatePortalBorder(arrival);

            var data = dataManager.getData();

            String mobWorld = data.getString("border.world", "");

            if (data.getBoolean("mob.active", false)
                    && !mobWorld.equals(arrival.getWorld().getName())) {

                String dimension = languageManager.get(
                        mobWorld.equals(
                                GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()
                        )
                                ? "portal-listener.dimension.nether"
                                : "portal-listener.dimension.overworld"
                );

                player.showTitle(
                        Title.title(
                                languageManager.getComponent(
                                        "portal-listener.title"
                                ),
                                languageManager.getComponent(
                                        "portal-listener.subtitle",
                                        "dimension",
                                        dimension
                                ),
                                Title.Times.times(
                                        Duration.ofMillis(250),
                                        Duration.ofSeconds(6),
                                        Duration.ofMillis(500)
                                )
                        )
                );

                player.sendMessage(
                        languageManager.getComponent(
                                "portal-listener.active-mob",
                                "dimension",
                                dimension
                        )
                );
            }

            return;
        }

        startNextChunk(arrival);
    }

    private void startNextChunk(Location location) {

        if (!startManager.isStarted() || !dataManager.isStarted()) {
            return;
        }

        if (borderManager.isActive()) return;

        borderManager.createBorder(location);
        if (!borderManager.isActive()) return;
        dataManager.saveBorder(location);
        Location preparedSpawn = mobManager.prepareSpawnLocation(location);
        randomizerManager.processChunk(location);
        if (!mobManager.spawnMob(location, preparedSpawn)) {

            borderManager.removeBorder();

            dataManager.getData().set("border.active", false);
            dataManager.save();
        }
    }

    @Override
    public GameWorldSettingsManager getWorldSettingsManager() {
        return worldSettingsManager;
    }

    public DataManager getDataManager() { return dataManager;}
    public GameTimerManager getTimerManager() { return timerManager;}
    public ChallengeMain getPlugin() { return plugin;}
    public BorderManager getBorderManager() { return borderManager;}
    public DifficultySettingsGUI getDifficultySettingsGUI() { return difficultySettingsGUI;}
    public GameSettingsGUI getGameSettingsGUI() { return gameSettingsGUI;}
    public GameSettingsManager getGameSettingsManager() { return gameSettingsManager;}
    public DifficultyManager getDifficultyManager() { return difficultyManager;}
    public MobExclusionGUI getMobExclusionGUI() { return mobExclusionGUI;}
    public LanguageManager getLanguageManager() { return languageManager;}
}
