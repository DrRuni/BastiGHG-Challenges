package runi.myddns.challenges.games.mobarmybattle.managers.event;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import runi.myddns.challenges.core.timer.GameTimerDisplay;
import runi.myddns.challenges.core.timer.GameTimerManager;
import runi.myddns.challenges.core.timer.GameTimerManager.TimerMode;
import runi.myddns.challenges.core.utils.GameColor;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;
import runi.myddns.challenges.games.mobarmybattle.managers.world.ResumeManager;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** MAB bestimmt Phasen und Teilnehmer. Der Core zählt und zeigt die Zeit an. */
public class TimerManager implements Listener {
    private final MobArmyBattleGame game;
    private final ResumeManager data;
    private final GameTimerManager timer;
    private final GameTimerDisplay display;
    private final Set<UUID> wavePlayers = new HashSet<>();
    private boolean transitioning;
    private boolean closed;

    public TimerManager(MobArmyBattleGame game) {
        this.game = game;
        data = game.getEventResume();
        timer = new GameTimerManager(
                game.getPlugin(), game.getId(), data::getConfig,
                this::saveState, this::hasActiveParticipant, "timer.time", 3600L
        );
        timer.setOnTimerEnd(this::finishCollection);
        display = new GameTimerDisplay(
                game.getPlugin(), timer, game.getId(),
                GameColor.MOB_ARMY_BATTLE.getBossBarColor(),
                BarStyle.SEGMENTED_6, () -> formatTime(getTimeInSeconds())
        );
        loadTime();
    }

    public MobArmyBattleGame game() { return game; }

    private void saveState() {
        data.saveTimerState(timer.getSeconds(), timer.isForward(), timer.getTotalSeconds());
    }

    public void loadTime() {
        if (closed || timer.isRunning()) return;
        timer.load();
        timer.setTotalSeconds(data.loadTimerTotalSeconds());
        timer.setMode(data.loadTimerDirection() ? TimerMode.COUNT_UP : TimerMode.COUNT_DOWN);
        updatePauseState();
    }

    public void updatePauseState() {
        if (!closed && data.isEventPaused() == timer.isRunning()) {
            data.setEventPaused(!timer.isRunning());
        }
    }

    public void markWaveSelection(Player player, boolean present) {
        if (present) wavePlayers.add(player.getUniqueId());
        else wavePlayers.remove(player.getUniqueId());
    }

    public boolean isTeamWorldPlayer(Player player) {
        return player != null && player.isOnline()
                && game.getTeamManager().isRegisteredParticipant(player)
                && data.isInPlayersTeamWorldGroup(player, player.getLocation());
    }

    private boolean hasActiveParticipant() {
        if (closed || !data.isEventStarted()) return false;
        int phase = data.loadPhase();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (phase == ResumeManager.PHASE_TEAMWELT) {
                if (isTeamWorldPlayer(p)) return true;
                continue;
            }
            if (!game.getTeamManager().isRegisteredParticipant(p)) continue;
            String world = p.getWorld().getName();
            if (phase == ResumeManager.PHASE_WAVEAUSWAHL
                    && world.equalsIgnoreCase("world_mobarmy_lobby")
                    && wavePlayers.contains(p.getUniqueId())) return true;
            if (phase == ResumeManager.PHASE_ARENA) {
                var arena = game.getArenaConfig().getActiveArena();
                if (arena != null && world.equalsIgnoreCase(arena.world())) return true;
            }
        }
        return false;
    }

    // Nur beim ersten GO aufrufen. Beim Fortsetzen bleibt die Gesamtzeit erhalten.
    public void startCollection() {
        if (closed || transitioning || !data.isEventStarted()
                || data.loadPhase() != ResumeManager.PHASE_TEAMWELT
                || timer.getSeconds() <= 0 || timer.isRunning()) return;
        timer.prepareCountdown(timer.getSeconds());
        startTimer();
    }

    public void startTimer() {
        if (closed || timer.isRunning() || transitioning || !data.isEventStarted()) return;
        int phase = data.loadPhase();
        if (phase == ResumeManager.PHASE_LOBBY) return;
        if (phase == ResumeManager.PHASE_TEAMWELT && timer.getSeconds() == 0) {
            // Wiederaufnahme nach einem Neustart im Übergang zur Waveauswahl.
            finishCollection();
            return;
        }
        timer.resume();
        updatePauseState();
        ensureBossBarExists();
        updateBossBar();
        if (timer.isRunning()) announce("timer-manager.started");
    }

    private void announce(String key) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (game.isMobArmyPlayer(p) && game.getTeamManager().isRegisteredParticipant(p)) {
                p.sendMessage(game.getLanguageManager().getComponent(key));
            }
        }
    }

    private void finishCollection() {
        if (closed || transitioning || timer.isForward()
                || data.loadPhase() != ResumeManager.PHASE_TEAMWELT
                || !data.isEventStarted()) return;
        transitioning = true;
        display.updateBossBar(null);
        game.getEventManager().handleTimerEnd();
    }

    public void startWaveTimer() {
        if (closed) return;
        transitioning = false;
        timer.setMode(TimerMode.COUNT_UP);
        timer.setTime(0);
        display.updateBossBar(null);
        startTimer();
    }

    public void pauseTimer() {
        if (closed || transitioning) return;
        boolean running = timer.isRunning();
        stopTimer();
        if (running) announce("timer-manager.paused");
    }

    public void stopTimer() {
        if (closed) return;
        timer.pause();
        updatePauseState();
        updateBossBar();
    }

    public void resetForLobby() {
        if (closed) return;
        transitioning = false;
        wavePlayers.clear();
        timer.prepareCountdown(3600L);
        updatePauseState();
        display.updateBossBar(null);
    }

    public void shutdown() {
        if (closed) return;
        if (game.getEventManager() != null) game.getEventManager().invalidateTimerTasks();
        stopTimer();
        closed = true;
        display.stop();
        wavePlayers.clear();
    }

    public boolean isRunning() { return timer.isRunning(); }
    public boolean isTicking() { return timer.isTicking(); }
    public boolean isForward() { return timer.isForward(); }
    public boolean isTransitioning() { return transitioning; }

    public int getTimeInSeconds() {
        return Math.clamp(timer.getSeconds(), 0, Integer.MAX_VALUE);
    }

    public void setTime(int seconds) {
        if (closed || transitioning) return;
        int value = Math.max(0, seconds);
        if (data.loadPhase() == ResumeManager.PHASE_LOBBY) {
            timer.setTotalSeconds(value);
        }
        timer.setTime(value);
        display.updateBossBar();
    }

    public void addTime(int seconds) {
        if (seconds > 0) setTime(Math.clamp(timer.getSeconds() + seconds, 0, Integer.MAX_VALUE));
    }

    public void removeTime(int seconds) {
        if (seconds > 0) setTime(Math.max(0, getTimeInSeconds() - seconds));
    }

    public void setForward(boolean forward) {
        if (closed || transitioning) return;
        timer.setMode(forward ? TimerMode.COUNT_UP : TimerMode.COUNT_DOWN);
        timer.save();
        display.updateBossBar();
    }

    public void ensureBossBarExists() {
        if (closed) return;
        display.start();
        display.ensureBossBarExists();
    }

    public void addPlayerToBossBar(Player player) {
        if (!closed) display.addPlayerToBossBar(player);
    }

    public void removeBossBarFor(Player player) {
        if (player == null) return;
        markWaveSelection(player, false);
        display.removeBossBarFor(player);
        if (!closed && timer.isRunning() && !game.hasOtherPlayers(player)) timer.save();
    }

    public void removeBossBar() { display.stop(); }
    public void updateBossBar() { display.updateBossBar(); }
    public void updateBossBar(String message) { display.updateBossBar(message); }

    private String formatTime(int timeInSeconds) {
        int days = timeInSeconds / 86400;
        int hours = (timeInSeconds % 86400) / 3600;
        int minutes = (timeInSeconds % 3600) / 60;
        int seconds = timeInSeconds % 60;

        if (days > 0) {
            String dayText =
                    days == 1
                            ? game.getLanguageManager().get(
                            "timer-manager.day"
                    )
                            : game.getLanguageManager().get(
                            "timer-manager.days"
                    );

            return String.format(
                    "§c%d §9%s, §c%02d§9h §c%02d§9m §c%02d§9s",
                    days,
                    dayText,
                    hours,
                    minutes,
                    seconds
            );
        }

        if (hours > 0) {
            return String.format(
                    "§c%d§9h §c%02d§9m §c%02d§9s",
                    hours,
                    minutes,
                    seconds
            );
        }

        if (minutes > 0) {
            return String.format(
                    "§c%d§9m §c%02d§9s",
                    minutes,
                    seconds
            );
        }

        return String.format(
                "§c%d§9%s",
                seconds,
                game.getLanguageManager().get(
                        "timer-manager.second-short"
                )
        );
    }

}
