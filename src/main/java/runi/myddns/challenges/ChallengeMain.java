package runi.myddns.challenges;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import runi.myddns.challenges.core.commands.*;
import runi.myddns.challenges.core.display.LobbyButtonManager;
import runi.myddns.challenges.core.display.LobbyDisplayManager;
import runi.myddns.challenges.core.display.ServerStatsDisplayManager;
import runi.myddns.challenges.core.files.PluginFileManager;
import runi.myddns.challenges.core.game.*;
import runi.myddns.challenges.core.gui.GameInfoGUI;
import runi.myddns.challenges.core.gui.LanguageSelectionGUI;
import runi.myddns.challenges.core.gui.WorldSettingsGUI;
import runi.myddns.challenges.core.game.info.GameInfoManager;
import runi.myddns.challenges.core.language.LanguageManager;
import runi.myddns.challenges.core.player.NightVisionManager;
import runi.myddns.challenges.core.player.PlayerGameDataListener;
import runi.myddns.challenges.core.player.PlayerGameDataManager;
import runi.myddns.challenges.core.reset.GameResetManager;
import runi.myddns.challenges.core.reset.ResetVoteCommand;
import runi.myddns.challenges.core.player.VoteManager;
import runi.myddns.challenges.core.respawn.RespawnManager;
import runi.myddns.challenges.core.server.ServerIconManager;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.core.world.*;
import runi.myddns.challenges.core.world.lobby.LobbyWorldManager;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;
import runi.myddns.challenges.games.levelblock.LevelBlockGame;
import runi.myddns.challenges.games.levelborder.LevelBorderGame;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;
import runi.myddns.challenges.listeners.*;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public final class ChallengeMain extends JavaPlugin {


    //TEST TPS
    private ServerStatsDisplayManager serverStatsDisplayManager;


    private WorldSourceManager worldSourceManager;
    private GameWorldManager gameWorldManager;
    private LobbyWorldManager lobbyWorldManager;
    private LobbyDisplayManager lobbyDisplayManager;
    private LanguageManager languageManager;
    private LanguageSelectionGUI languageSelectionGUI;
    private GameManager gameManager;
    private GameStateManager gameStateManager;
    private PlayerGameDataManager playerGameDataManager;
    private NightVisionManager nightVisionManager;
    private WorldSettingsGUI worldSettingsGUI;
    private GameResetManager gameResetManager;
    private VoteManager voteManager;
    private GameInfoGUI gameInfoGUI;
    private GameInfoManager gameInfoManager;

    @Override
    public void onLoad() {
        printLoadingMessage();
    }

    @Override
    public void onEnable() {
        ServerIconManager serverIconManager = new ServerIconManager(this);

        serverStatsDisplayManager = new ServerStatsDisplayManager(this);
        serverStatsDisplayManager.start();

        getServer().getPluginManager().registerEvents(
                new ServerStatsCommand(serverStatsDisplayManager),
                this
        );

        new PluginFileManager(this).checkFilesOnStartup();

        setupWorlds();
        setupLanguage();
        setupLobby();
        WorldProtectionManager worldProtectionManager = new WorldProtectionManager();
        getServer().getPluginManager().registerEvents(worldProtectionManager, this);
        getServer().getPluginManager().registerEvents(new LobbyRespawnListener(this, lobbyWorldManager), this);

        worldProtectionManager.applyLoadedWorlds();
        setupGames();

        gameInfoManager = new GameInfoManager(this);
        gameInfoGUI = new GameInfoGUI(this);
        worldSettingsGUI = new WorldSettingsGUI(this);
        LobbyButtonManager lobbyButtonManager = new LobbyButtonManager(this, lobbyDisplayManager, gameManager);
        nightVisionManager = new NightVisionManager(this);
        nightVisionManager.startDurationTicker();
        playerGameDataManager = new PlayerGameDataManager(this);
        playerGameDataManager.startAutoSave();
        voteManager = new VoteManager(this);

        registerListeners(serverIconManager, lobbyButtonManager);
        createLobbyDisplay(lobbyButtonManager);
        registerCommands();

        printReadyMessage();
    }

    private void setupWorlds() {
        worldSourceManager = new WorldSourceManager(this);
        gameWorldManager = new GameWorldManager(this, worldSourceManager);
        worldSourceManager.prepareAllWorlds();
        lobbyWorldManager = new LobbyWorldManager(this);
        lobbyWorldManager.loadWorld();
        gameResetManager = new GameResetManager(this);
    }

    private void setupLanguage() {
        languageManager = new LanguageManager(this);
        languageSelectionGUI = new LanguageSelectionGUI(this);
    }

    private void setupLobby() {
        lobbyDisplayManager = new LobbyDisplayManager(this);
    }

    private void setupGames() {
        gameStateManager = new GameStateManager(this);
        gameManager = new GameManager();
        gameManager.registerGame(new MobArmyBattleGame(this, lobbyDisplayManager));
        gameManager.registerGame(new LevelBorderGame(this));
        gameManager.registerGame(new LevelBlockGame(this));
        gameManager.registerGame(new ChunkRandomizerGame(this));

        gameStateManager.resetRuntimeState();

        String savedGameId = gameStateManager.getSelectedGame();

        if (!savedGameId.equalsIgnoreCase("none")) gameManager.selectGame(savedGameId);
    }

    private void registerListeners(ServerIconManager serverIconManager, LobbyButtonManager lobbyButtonManager) {
        getServer().getPluginManager().registerEvents(languageSelectionGUI, this);
        getServer().getPluginManager().registerEvents(lobbyButtonManager, this);
        getServer().getPluginManager().registerEvents(worldSettingsGUI, this);
        getServer().getPluginManager().registerEvents(serverIconManager, this);
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerGameDataListener(this), this);
        getServer().getPluginManager().registerEvents(nightVisionManager, this);
        getServer().getPluginManager().registerEvents(new UltraUltraHardcoreListener(this), this);
        getServer().getPluginManager().registerEvents(gameInfoGUI, this);
        getServer().getPluginManager().registerEvents(new ProtectedEntityCommandListener(), this);
        getServer().getPluginManager().registerEvents(new GamePortalListener(this), this);
        getServer().getPluginManager().registerEvents(new RespawnManager(this), this);
    }

    private void createLobbyDisplay(LobbyButtonManager lobbyButtonManager) {
        getServer().getScheduler().runTaskLater(this, () -> {
            lobbyDisplayManager.createShowcaseDisplay(lobbyWorldManager.getLobbyWorld());
            lobbyButtonManager.createButtons(lobbyWorldManager.getLobbyWorld());

            ChallengeGame selectedGame = gameManager.getSelectedGame();

            if (selectedGame != null) {
                lobbyDisplayManager.setSelectedGame(selectedGame.getDisplayName());
            }

            lobbyDisplayManager.clearLoadConsole();

            getServer().getScheduler().runTaskLater(
                    this,
                    () -> lobbyDisplayManager.setLoadStatus(
                            languageManager.get("lobby-display.waiting-for-load"),
                            GREY
                    ),
                    5L
            );
        }, 2L);
    }

    private void registerCommands() {

        var language = getCommand("language");
        if (language != null) {
            language.setExecutor(new LanguageCommand(this));
        }

        var challenge = getCommand("challenge");
        if (challenge != null) {
            ChallengeCommand challengeCommand = new ChallengeCommand(this);
            challenge.setExecutor(challengeCommand);
            challenge.setTabCompleter(challengeCommand);
        }

        var lobby = getCommand("lobby");
        if (lobby != null) {
            lobby.setExecutor(new LobbyCommand(this));
        }

        var gameSettings = getCommand("gamesettings");
        if (gameSettings != null) {
            gameSettings.setExecutor(new GameSettingsCommand(this));
        }

        var worldSettings = getCommand("worldsettings");
        if (worldSettings != null) {
            worldSettings.setExecutor(new WorldSettingsCommand(this));
        }

        var info = getCommand("info");
        if (info != null) {
            InfoCommand infoCommand = new InfoCommand(this);
            info.setExecutor(infoCommand);
            info.setTabCompleter(infoCommand);
        }

        var resetVote = getCommand("resetvote");
        if (resetVote != null) {
            resetVote.setExecutor(new ResetVoteCommand(this));
        }

        var reset = getCommand("reset");

        if (reset != null) {
            ResetShortcutCommand resetCommand = new ResetShortcutCommand(this);
            reset.setExecutor(resetCommand);
            reset.setTabCompleter(resetCommand);
        }
    }

    @Override
    public void onDisable() {


        //TEST TPS
        if (serverStatsDisplayManager != null) {
            serverStatsDisplayManager.stop();
        }



        if (gameManager != null) {

            ChallengeGame game =
                    gameManager.getSelectedGame();

            if (playerGameDataManager != null) {
                playerGameDataManager.saveOnlinePlayers();
            }

            if (game != null && game.isLoaded()) {
                game.shutdown();
            }
        }

        if (lobbyDisplayManager != null) {
            lobbyDisplayManager.removeAllDisplayEntities();
        }
    }

    private void printLoadingMessage() {
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.COPPER + "  ═══════════════  BastiGHG Challenges  ═══════════════" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.COPPER + "  ═══════════════════  Fan Project  ═══════════════════" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.COPPER + "                         " + getDisplayVersion() + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.COPPER + "                      L O A D I N G" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage("");
    }

    private void printReadyMessage() {
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_GOLDEN_LIME + "  ═══════════════  BastiGHG Challenges  ═══════════════" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_GOLDEN_LIME + "  ═══════════════════  Fan Project  ═══════════════════" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_GOLDEN_LIME + "                         " + getDisplayVersion() + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_GOLDEN_LIME + "                        R E A D Y" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage("");
    }

    public String getDisplayVersion() { return "V" + getPluginMeta().getVersion();}
    public GameManager getGameManager() { return gameManager; }
    public LobbyWorldManager getLobbyWorldManager() { return lobbyWorldManager; }
    public LobbyDisplayManager getLobbyDisplayManager() { return lobbyDisplayManager; }
    public LanguageManager getLanguageManager() { return languageManager; }
    public LanguageSelectionGUI getLanguageSelectionGUI() { return languageSelectionGUI; }
    public GameStateManager getGameStateManager() { return gameStateManager; }
    public PlayerGameDataManager getPlayerGameDataManager() { return playerGameDataManager; }
    public WorldSourceManager getWorldSourceManager() { return worldSourceManager; }
    public GameWorldManager getGameWorldManager() { return gameWorldManager; }
    public WorldSettingsGUI getWorldSettingsGUI() { return worldSettingsGUI;}
    public GameResetManager getGameResetManager() { return gameResetManager;}
    public VoteManager getVoteManager() { return voteManager;}
    public GameInfoGUI getGameInfoGUI() { return gameInfoGUI;}
    public GameInfoManager getGameInfoManager() { return gameInfoManager;}
    public NightVisionManager getNightVisionManager() { return nightVisionManager;}
}