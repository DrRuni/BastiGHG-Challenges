package runi.myddns.challenges.games.mobarmybattle.managers.event;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import runi.myddns.challenges.core.utils.GameColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import runi.myddns.challenges.games.mobarmybattle.managers.world.ResumeManager;
import runi.myddns.challenges.core.utils.ConsoleColor;
import runi.myddns.challenges.core.utils.ResetMessageUtil;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;
import runi.myddns.challenges.games.mobarmybattle.managers.world.TeleportManager;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

public class EventManager {

    private final MobArmyBattleGame game;
    private final MobSaveManager mobSaveManager;
    private boolean eventHandlingDisabled = false;
    private BukkitRunnable monitoringTask = null;

    public void enableEventHandling() {
        this.eventHandlingDisabled = false;
    }

    public EventManager(MobArmyBattleGame game, MobSaveManager mobSaveManager) {
        this.game = game;
        this.mobSaveManager = mobSaveManager;
    }

    private long generation;

    private boolean validRun(long id) {
        return generation == id && game.isLoaded() && game.getEventManager() == this;
    }

    public void invalidateTimerTasks() {
        generation++;
    }

    public void startEvent() {

        if (eventHandlingDisabled) {
            game.getPlugin().getLogger().info("⏹️ Event handling disabled – event start prevented.");
            return;
        }

        if (game.getEventResume().isEventStarted()) return;

        if (game.getTimerManager().getTimeInSeconds() <= 0) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!game.isMobArmyPlayer(player)) continue;
                player.sendMessage(
                        game.getLanguageManager().getComponent(
                                "event-manager.timer-not-set"
                        )
                );
                game.getTimerGUI().open(player);
            }
            return;
        }

        boolean allPlayersHaveTeam = true;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isMobArmyPlayer(player)) continue;
            String team = game.getTeamManager().getPlayerTeam(player);

            if (team == null || team.equalsIgnoreCase("Kein Team")) {
                allPlayersHaveTeam = false;
                player.sendMessage(
                        game.getLanguageManager().getComponent(
                                "event-manager.no-team"
                        )
                );
                game.getTeamSelectionGUI().openGUI(player);
            }
        }

        if (!allPlayersHaveTeam) {
            game.getTeamManager().waitForAllTeamsAndStart();
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isMobArmyPlayer(player)) continue;
            String team = game.getTeamManager().getPlayerTeam(player);

            if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

            player.closeInventory();

            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_PLAYER_LEVELUP,
                    1.0F,
                    1.0F
            );

            player.showTitle(
                    Title.title(
                            game.getLanguageManager().getComponent(
                                    "event-manager.start.title"
                            ),
                            game.getLanguageManager().getComponent(
                                    "event-manager.start.subtitle"
                            ),
                            Title.Times.times(
                                    Duration.ofMillis(500),
                                    Duration.ofSeconds(3),
                                    Duration.ofMillis(500)
                            )
                    )
            );
        }

        long runId = ++generation;
        new BukkitRunnable() {
            @Override
            public void run() {

                if (!validRun(runId)) return;
                teleportPlayersToTeamWorlds();

                new BukkitRunnable() {
                    @Override
                    public void run() {
                        if (!validRun(runId)) { cancel(); return; }
                        if (!areTeamPlayersInTeamWorlds()) {
                            return;
                        }

                        cancel();

                        for (Player player : Bukkit.getOnlinePlayers()) {
                            if (!game.isMobArmyPlayer(player)) continue;
                            String team = game.getTeamManager().getPlayerTeam(player);
                            if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

                            player.showTitle(
                                    Title.title(
                                            game.getLanguageManager().getComponent(
                                                    "event-manager.prepare.title"
                                            ),
                                            game.getLanguageManager().getComponent(
                                                    "event-manager.prepare.subtitle"
                                            ),
                                            Title.Times.times(
                                                    Duration.ofMillis(500),
                                                    Duration.ofSeconds(2),
                                                    Duration.ofMillis(500)
                                            )
                                    )
                            );
                        }

                        Bukkit.getScheduler().runTaskLater(
                                game.getPlugin(),
                                () -> {
                                    if (validRun(runId)) StartCountdownEvent(runId, game.getTimerManager()::startCollection);
                                },
                                80L
                        );
                    }
                }.runTaskTimer(game.getPlugin(), 5L, 5L);
            }
        }.runTaskLater(game.getPlugin(), 60L);
    }

    private void StartCountdownEvent(long runId, Runnable onFinished) {

        new BukkitRunnable() {
            private static final int COUNTDOWN_SECONDS = 5;
            private int countdown = COUNTDOWN_SECONDS;

            @Override
            public void run() {

                if (!validRun(runId)) { cancel(); return; }
                if (countdown > 0) {

                    TextColor color = GameColor.MOB_ARMY_BATTLE
                            .getCountdownColor(countdown, COUNTDOWN_SECONDS);

                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (!game.isMobArmyPlayer(player)) continue;
                        String team = game.getTeamManager().getPlayerTeam(player);
                        if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

                        player.showTitle(
                                Title.title(
                                        Component.text(
                                                countdown,
                                                color
                                        ),
                                        Component.empty(),
                                        Title.Times.times(
                                                Duration.ZERO,
                                                Duration.ofMillis(1250),
                                                Duration.ZERO
                                        )
                                )
                        );

                        Sounds.playCountdown(player);
                    }

                    countdown--;

                } else {

                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (!game.isMobArmyPlayer(player)) continue;
                        String team = game.getTeamManager().getPlayerTeam(player);
                        if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

                        player.showTitle(
                                Title.title(
                                        game.getLanguageManager().getComponent(
                                                "event-manager.countdown.go"
                                        ),
                                        Component.empty(),
                                        Title.Times.times(
                                                Duration.ZERO,
                                                Duration.ofMillis(1500),
                                                Duration.ofMillis(500)
                                        )
                                )
                        );

                        Sounds.playGo(player);
                    }

                    cancel();

                    if (onFinished != null) {
                        Bukkit.getScheduler().runTaskLater(game.getPlugin(), () -> {
                            if (validRun(runId)) onFinished.run();
                        }, 15L);
                    }
                }
            }
        }.runTaskTimer(game.getPlugin(), 0L, 20L);
    }

    private void teleportPlayersToTeamWorlds() {

        game.getEventResume().setEventStarted(true);

        mobSaveManager.setMobSaveMode(MobSaveManager.MobSaveMode.ENABLED);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isMobArmyPlayer(player)) continue;
            String team = game.getTeamManager().getPlayerTeam(player);

            if (team == null || team.equalsIgnoreCase("Kein Team")) {
                player.sendMessage(
                        game.getLanguageManager().getComponent(
                                "event-manager.no-team"
                        )
                );
                continue;
            }

            String worldName = team.equalsIgnoreCase("rot") ? "world_rot"
                    : team.equalsIgnoreCase("blau") ? "world_blau" : null;

            if (worldName == null) {
                game.getPlugin().getLogger().warning(
                        "Player " + player.getName()
                                + " has an invalid team: " + team
                );
                continue;
            }

            World teamWorld = Bukkit.getWorld(worldName);

            if (teamWorld == null) {
                game.getPlugin().getLogger().warning(
                        "World '" + worldName + "' does not exist!"
                );

                player.sendMessage(
                        game.getLanguageManager().getComponent(
                                "event-manager.team-world-not-found",
                                "world",
                                worldName
                        )
                );

                continue;
            }

            Location spawnLocation = getSafeSpawn(teamWorld);

            player.teleport(spawnLocation);
            player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation(), 100, 0.5, 1, 0.5, 0.1);
            Sounds.playTeleport(player);
            resetPlayerState(player);

            if (team.equalsIgnoreCase("blau")) {
                game.getTeamEquipmentManager().giveEquipment(player, "blue");
            } else if (team.equalsIgnoreCase("rot")) {
                game.getTeamEquipmentManager().giveEquipment(player, "red");
            }

            game.getBundleManager().giveTeamBundle(player);

            game.getEventResume().savePlayerSpawn(
                    player,
                    player.getLocation()
            );
        }

        game.getEventResume().savePhase(ResumeManager.PHASE_TEAMWELT);
    }

    private Location getSafeSpawn(World world) {
        if (world == null) return null;

        Location loc = world.getSpawnLocation().clone().add(0.5, 1, 0.5);

        Material block = loc.getBlock().getType();
        if (block == Material.WATER || block == Material.LAVA) {
            loc.add(0, 2, 0);
        }

        return loc;
    }

    private boolean areTeamPlayersInTeamWorlds() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isMobArmyPlayer(player)) continue;
            String team = game.getTeamManager().getPlayerTeam(player);
            if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

            String worldName =
                    player.getWorld().getName().toLowerCase(Locale.ROOT);

            if (team.equalsIgnoreCase("rot") && !worldName.equals("world_rot")) {
                return false;
            }

            if (team.equalsIgnoreCase("blau") && !worldName.equals("world_blau")) {
                return false;
            }
        }

        return true;
    }

    private void resetPlayerState(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        AttributeInstance maxHealth =
                player.getAttribute(Attribute.MAX_HEALTH);

        if (maxHealth != null) {
            player.setHealth(maxHealth.getValue());
        }
        player.setFoodLevel(20);
        player.setSaturation(20);
        player.setExp(0f);
        player.setLevel(0);
        player.setTotalExperience(0);
        player.setInvulnerable(false);
        player.getInventory().clear();
        player.getInventory().setArmorContents(
                new ItemStack[4]
        );
        player.getActivePotionEffects().forEach(effect ->
                player.removePotionEffect(effect.getType())
        );

        game.getPlugin().getNightVisionManager().clearTracking(player);
        game.getWorldSettingsManager().applyPlayerSettings(player);
        player.updateInventory();
    }

    public void handleTimerEnd() {
        mobSaveManager.setMobSaveMode(MobSaveManager.MobSaveMode.DISABLED);

        if (eventHandlingDisabled) {
            game.getPlugin().getLogger().info("⏹️ EventHandling ist deaktiviert – handleTimerEnd() wird abgebrochen.");
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isMobArmyPlayer(player)) continue;
            String team = game.getTeamManager().getPlayerTeam(player);
            NamedTextColor color =
                    "rot".equalsIgnoreCase(team)
                            ? NamedTextColor.RED
                            : "blau".equalsIgnoreCase(team)
                            ? NamedTextColor.BLUE
                            : NamedTextColor.GRAY;

            player.showTitle(
                    Title.title(
                            game.getLanguageManager()
                                    .getComponent("event-manager.timer-end.title")
                                    .color(color),
                            game.getLanguageManager()
                                    .getComponent("event-manager.timer-end.subtitle")
                                    .color(color),
                            Title.Times.times(
                                    Duration.ofSeconds(1),
                                    Duration.ofSeconds(6),
                                    Duration.ofSeconds(1)
                            )
                    )
            );

            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_PLAYER_LEVELUP,
                    1f, 1f
            );
        }

        long runId = generation;
        new BukkitRunnable() {
            @Override
            public void run() {

                if (!validRun(runId) || !game.getTimerManager().isTransitioning()
                        || game.getEventResume().loadPhase() != ResumeManager.PHASE_TEAMWELT) return;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!game.isMobArmyPlayer(player)) continue;
                    String team = game.getTeamManager().getPlayerTeam(player);
                    if (team == null) {
                        player.sendMessage(
                                game.getLanguageManager().getComponent(
                                        "event-manager.no-team"
                                )
                        );
                        continue;
                    }

                    TeleportManager.teleportToWaveSelection(game, player);

                    game.getArenaCompassManager().giveMonsterCompass(player);

                    player.spawnParticle(
                            Particle.PORTAL,
                            player.getLocation(),
                            100,
                            0.5, 1, 0.5, 0.1
                    );
                    Sounds.playTeleport(player);

                    player.sendMessage(
                            game.getLanguageManager().getComponent(
                                    "event-manager.wave-selection.teleported"
                            )
                    );

                    game.getEventResume().savePlayerSpawn(
                            player,
                            player.getLocation()
                    );
                }

                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!game.isMobArmyPlayer(p)) continue;
                    String team = game.getTeamManager().getPlayerTeam(p);
                    if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

                    p.sendMessage(Component.empty());
                    p.sendMessage(
                            game.getLanguageManager().getComponent(
                                    "event-manager.wave-selection.message"
                            )
                    );
                    p.sendMessage(Component.empty());
                }

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!game.isMobArmyPlayer(player)) continue;
                    String team = game.getTeamManager().getPlayerTeam(player);
                    if (team == null || team.equalsIgnoreCase("Kein Team")) continue;

                    NamedTextColor titleColor =
                            "rot".equalsIgnoreCase(team)
                                    ? NamedTextColor.RED
                                    : "blau".equalsIgnoreCase(team)
                                    ? NamedTextColor.BLUE
                                    : NamedTextColor.GRAY;

                    player.showTitle(
                            Title.title(
                                    game.getLanguageManager()
                                            .getComponent("event-manager.wave-selection.title")
                                            .color(titleColor),
                                    game.getLanguageManager().getComponent(
                                            "event-manager.wave-selection.subtitle"
                                    ),
                                    Title.Times.times(
                                            Duration.ofSeconds(1),
                                            Duration.ofSeconds(5),
                                            Duration.ofSeconds(1)
                                    )
                            )
                    );
                    player.setGameMode(GameMode.SURVIVAL);
                    AttributeInstance maxHealth =
                            player.getAttribute(Attribute.MAX_HEALTH);

                    if (maxHealth != null) {
                        player.setHealth(maxHealth.getValue());
                    }
                    player.setFoodLevel(20);
                    player.setSaturation(20f);
                }

                game.getEventResume().savePhase(ResumeManager.PHASE_WAVEAUSWAHL);
                game.getTimerManager().startWaveTimer();
            }
        }.runTaskLater(game.getPlugin(), 100L);
    }

    public void resetEventState() {
        game.getEventResume().setEventStarted(false);
        this.eventHandlingDisabled = false;

        if (monitoringTask != null) {
            monitoringTask.cancel();
            monitoringTask = null;
        }
    }

    public void resetGame() {
        resetGame(true);
    }

    public void resetGame(boolean teleportToMobArmyLobby) {

        invalidateTimerTasks();
        game.getResetManager().clearWaveSelectionChests();

        ResumeManager resume = game.getEventResume();

        resume.beginBatch();

        game.getArenaManager().resetArena();


        List<Player> players = new java.util.ArrayList<>(
                Bukkit.getOnlinePlayers().stream()
                        .filter(game::isMobArmyPlayer)
                        .toList()
        );

        for (Player p : players) {
            game.getPlugin().getPlayerGameDataManager().clearPlayerState(p);
            game.getPlugin().getNightVisionManager().clearTracking(p);
            game.getWorldSettingsManager().applyPlayerSettings(p);
            p.setRespawnLocation(null, true);
            p.setGameMode(GameMode.SURVIVAL);
            p.setInvulnerable(false);

            if (teleportToMobArmyLobby) {
                TeleportManager.teleport(game, p, "world_mobarmy_lobby");
            }

            AttributeInstance maxHealth = p.getAttribute(Attribute.MAX_HEALTH);

            if (maxHealth != null) {
                p.setHealth(maxHealth.getValue());
            }

            p.updateInventory();

            Bukkit.getScheduler().runTaskLater(game.getPlugin(), () -> {
                if (!p.isOnline()) return;
                Sounds.playReset(p);
            }, 3L);
        }

        game.getPlugin()
                .getPlayerGameDataManager()
                .deleteGamePlayerData(game.getId());

        TimerManager timerManager = game.getTimerManager();
        timerManager.resetForLobby();

        game.getBlockRandomizerManager().resetRandomizer();

        game.getTeamManager().resetTeams();
        game.getBundleGUI().clearTeamInventories();
        mobSaveManager.clearAllMobData();

        game.getWaveManager().getAllTeams()
                .forEach(team -> game.getWaveManager().resetWaves(team));

        game.getWaveStorage().saveWaves();
        resetEventState();
        game.getEventResume().reseteventdaten();

        for (Player p : players) {
            game.getScoreboardSwitcher().removePlayer(p);
        }

        game.getTeamManager().loadTeams();
        game.getTeamScoreboardManager().rebuildBoard();
        game.getTeamEquipmentManager().resetAllEquipment();

        for (Player p : players) {
            game.getScoreboardSwitcher().switchToTeam(p);
        }

        timerManager.ensureBossBarExists();
        timerManager.updatePauseState();

        resume.endBatch();

        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ConsoleColor.DARK_RED + "   ⚠  MobArmyBattle wurde komplett zurückgesetzt!" + ConsoleColor.RESET);
        Bukkit.getConsoleSender().sendMessage("");

        if (teleportToMobArmyLobby) {
            ResetMessageUtil.finish(
                    game.getLanguageManager(),
                    "reset-messages.game.finished",
                    "reset-messages.game.details"
            );
        }
    }
}
