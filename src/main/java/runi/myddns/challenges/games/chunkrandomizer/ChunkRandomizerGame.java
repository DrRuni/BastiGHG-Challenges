package runi.myddns.challenges.games.chunkrandomizer;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.timer.GameTimerManager;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.core.world.GameWorldSettingsManager;
import runi.myddns.challenges.games.chunkrandomizer.commands.ChunkRandomizerCommand;
import runi.myddns.challenges.games.chunkrandomizer.gui.DifficultySettingsGUI;
import runi.myddns.challenges.games.chunkrandomizer.gui.GameSettingsGUI;
import runi.myddns.challenges.games.chunkrandomizer.listeners.PlayerListener;
import runi.myddns.challenges.games.chunkrandomizer.listeners.PortalListener;
import runi.myddns.challenges.games.chunkrandomizer.managers.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;

public class ChunkRandomizerGame implements ChallengeGame {

    private final ChallengeMain plugin;
    private final GameWorldSettingsManager worldSettingsManager;
    private final ChallengeManager randomizerManager;
    private final DataManager dataManager;
    private final GameTimerManager timerManager;
    private final TimerManager timerDisplayManager;
    private final MobManager mobManager;
    private PlayerListener playerListener;
    private final PortalManager portalManager;
    private PortalListener portalListener;
    private final DifficultySettingsGUI difficultySettingsGUI;
    private final GameSettingsGUI gameSettingsGUI;
    private final GameSettingsManager gameSettingsManager;

    private boolean loaded = false;
    private boolean loading = false;

    private BukkitTask loadTask;

    private final BorderManager borderManager;
    private final StartManager startManager;

    public ChunkRandomizerGame(ChallengeMain plugin) {
        this.plugin = plugin;
        this.borderManager = new BorderManager();
        this.startManager = new StartManager(plugin, borderManager);
        this.dataManager = new DataManager(plugin);
        this.gameSettingsManager = new GameSettingsManager(plugin);
        this.borderManager.setBorderChangeListener(location -> {
            dataManager.savePortalAnchor(location);
            dataManager.saveBorder(location.getWorld());
        });
        this.mobManager = new MobManager(plugin, startManager, dataManager, this::onChallengeMobDefeated);
        this.timerManager = new GameTimerManager(plugin, getId());
        this.timerDisplayManager = new TimerManager(plugin, timerManager, startManager);
        this.randomizerManager = new ChallengeManager(plugin, borderManager, startManager, dataManager, this::startNextChunk);
        this.portalManager = new PortalManager(this);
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
    public GameWorldSettingsManager getWorldSettingsManager() {
        return worldSettingsManager;
    }

    @Override
    public void openSettings(Player player) {gameSettingsGUI.open(player);}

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

        loadTask = Bukkit.getScheduler().runTaskLater(
                plugin,
                this::runLoadSequence,
                2L
        );
    }

    private void runLoadSequence() {

        runStep(
                "ChunkRandomizer: Welten laden",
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
                        "ChunkRandomizer: Spieleinstellungen laden",
                        () -> {
                            worldSettingsManager.load();
                            worldSettingsManager.applyAll();
                            gameSettingsManager.load();
                        },

                        () -> runStep(
                                "ChunkRandomizer: Spieldaten laden",
                                () -> {
                                    dataManager.load();
                                    timerManager.load();
                                },

                                () -> runStep(
                                        "ChunkRandomizer: Overworld vorbereiten",
                                        () -> preloadWorld(
                                                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD,
                                                3
                                        ),

                                        () -> runStep(
                                                "ChunkRandomizer: Nether vorbereiten",
                                                () -> preloadWorld(
                                                        GameWorldDefinition.CHUNK_RANDOMIZER_NETHER,
                                                        2
                                                ),

                                                () -> runStep(
                                                        "ChunkRandomizer: End vorbereiten",
                                                        () -> preloadWorld(
                                                                GameWorldDefinition.CHUNK_RANDOMIZER_END,
                                                                2
                                                        ),

                                                        () -> runStep(
                                                                "ChunkRandomizer: Event wiederherstellen",
                                                                () -> {
                                                                    boolean restored =
                                                                            startManager.restore(dataManager);

                                                                    borderManager.restorePortalBorderOriginals(
                                                                            dataManager.loadPortalBorderOriginals()
                                                                    );

                                                                    if (restored) {

                                                                        dataManager.restoreOriginalBorder(borderManager);
                                                                        dataManager.restoreInactiveBorder();


                                                                        if (dataManager.getData().getBoolean("border.active", false)) {

                                                                            World[] worlds = {
                                                                                    Bukkit.getWorld(
                                                                                            GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName()
                                                                                    ),
                                                                                    Bukkit.getWorld(
                                                                                            GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()
                                                                                    )
                                                                            };

                                                                            for (World world : worlds) {
                                                                                if (world == null) continue;

                                                                                Location anchor = dataManager.getPortalAnchor(world);

                                                                                if (anchor != null) {
                                                                                    borderManager.activatePortalBorder(anchor);
                                                                                }
                                                                            }

                                                                        } else {
                                                                            borderManager.removePortalBorders();
                                                                        }

                                                                        dataManager.savePortalBorderOriginals(
                                                                                borderManager.getPortalBorderOriginals()
                                                                        );

                                                                        if (dataManager.getData()
                                                                                .getBoolean("border.active", false)) {

                                                                            if (!mobManager.restoreMob()) {
                                                                                plugin.getLogger().warning(
                                                                                        "ChunkRandomizer: Challenge-Mob konnte nicht wiederhergestellt werden!"
                                                                                );
                                                                            }
                                                                        }

                                                                        timerManager.resume();
                                                                        timerDisplayManager.start();
                                                                    }
                                                                },

                                                                () -> runStep(
                                                                        "ChunkRandomizer: Listener registrieren",
                                                                        () -> {
                                                                            Bukkit.getPluginManager()
                                                                                    .registerEvents(randomizerManager, plugin);

                                                                            Bukkit.getPluginManager()
                                                                                    .registerEvents(mobManager, plugin);

                                                                            Bukkit.getPluginManager()
                                                                                    .registerEvents(gameSettingsGUI, plugin);

                                                                            Bukkit.getPluginManager()
                                                                                    .registerEvents(difficultySettingsGUI, plugin);

                                                                            playerListener = new PlayerListener(this);

                                                                            Bukkit.getPluginManager()
                                                                                    .registerEvents(playerListener, plugin);

                                                                            portalListener = new PortalListener(this, portalManager);
                                                                            Bukkit.getPluginManager().registerEvents(portalListener, plugin);

                                                                            var command = plugin.getCommand("chunkrandomizer");

                                                                            if (command != null) {
                                                                                ChunkRandomizerCommand executor =
                                                                                        new ChunkRandomizerCommand(plugin, this);

                                                                                command.setExecutor(executor);
                                                                                command.setTabCompleter(executor);
                                                                            }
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

        loadTask = Bukkit.getScheduler().runTaskLater(
                plugin,
                next,
                15L
        );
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

    private void finishLoading() {
        loadTask = null;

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
        dataManager.save();
        timerManager.pause();
        borderManager.removePortalBorders();
        dataManager.savePortalBorderOriginals(borderManager.getPortalBorderOriginals());
        startManager.stop();
        mobManager.shutdown();

        if (playerListener != null) {
            HandlerList.unregisterAll(playerListener);
            playerListener = null;
        }

        if (portalListener != null) {
            HandlerList.unregisterAll(portalListener);
            portalListener = null;
        }


        HandlerList.unregisterAll(mobManager);
        HandlerList.unregisterAll(randomizerManager);
        HandlerList.unregisterAll(gameSettingsGUI);
        HandlerList.unregisterAll(difficultySettingsGUI);

        randomizerManager.reset();
    }

    @Override
    public void unload() {
        if (!loaded && !loading) return;
        if (!canUnload()) return;

        if (loadTask != null) {
            loadTask.cancel();
            loadTask = null;
        }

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

    @Override
    public void startPlayers(Collection<? extends Player> players) {
        if (!loaded) return;

        for (Player player : players) {
            joinActiveGame(player);
        }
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

            dataManager.saveOriginalBorder(borderManager);
            dataManager.saveGameStart(location);
            dataManager.saveBorder(location.getWorld());
            randomizerManager.processChunk(location);

            if (!mobManager.spawnMob(location)) {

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

    public void resetGameData() {

        // Timeranzeige und Spielzeit stoppen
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
        borderManager.removePortalBorders();
        startManager.stop();
        randomizerManager.reset();
        dataManager.reset();
        plugin.getPlayerGameDataManager().resetGamePlayerData(getId());
        timerManager.load();
        plugin.getLogger().info(
                "ChunkRandomizer: GameData vollständig zurückgesetzt."
        );
    }

    @Override
    public void leavePlayer(Player player) {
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

    @Override
    public boolean canUnload() {
        return hasNoPlayers();
    }

    private void onChallengeMobDefeated() {

        if (!startManager.isStarted()) return;

        borderManager.removePortalBorders();
        borderManager.removeBorder();
        dataManager.savePortalBorderOriginals(borderManager.getPortalBorderOriginals());
        dataManager.getData().set("border.active", false);
        dataManager.save();

        plugin.getLogger().info(
                "ChunkRandomizer: Mob besiegt - WorldBorder freigegeben."
        );
    }

    private void startNextChunk(Location location) {

        if (!startManager.isStarted() || !dataManager.isStarted()) {
            return;
        }

        if (borderManager.isActive()) return;

        borderManager.createBorder(location);

        randomizerManager.processChunk(location);

        if (mobManager.spawnMob(location)) {

            dataManager.saveBorder(location.getWorld());

        } else {

            borderManager.removeBorder();

            dataManager.getData().set("border.active", false);
            dataManager.save();
        }
    }

    public DataManager getDataManager() { return dataManager;}
    public GameTimerManager getTimerManager() { return timerManager;}
    public ChallengeMain getPlugin() { return plugin;}
    public BorderManager getBorderManager() { return borderManager;}
    public DifficultySettingsGUI getDifficultySettingsGUI() { return difficultySettingsGUI;}
    public GameSettingsGUI getGameSettingsGUI() { return gameSettingsGUI;}
    public GameSettingsManager getGameSettingsManager() { return gameSettingsManager;}
}


