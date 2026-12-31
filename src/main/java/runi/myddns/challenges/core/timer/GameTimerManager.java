package runi.myddns.challenges.core.timer;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;

public class GameTimerManager {

    public enum TimerMode {
        COUNT_UP,
        COUNT_DOWN
    }

    private static final int SAVE_INTERVAL_SECONDS = 10;
    private final JavaPlugin plugin;
    private final String gameId;
    private final Supplier<FileConfiguration> sharedData;
    private final Runnable saveData;
    private final BooleanSupplier runningCondition;
    private final String timePath;
    private final long defaultSeconds;
    private int elapsed;

    private File file;
    private long seconds;
    private long totalSeconds;
    private BukkitTask task;
    private TimerMode mode = TimerMode.COUNT_UP;

    private Runnable onTimerEnd;

    public GameTimerManager(JavaPlugin plugin, String gameId) {
        this(plugin, gameId, null, null);
    }

    public GameTimerManager(
            JavaPlugin plugin,
            String gameId,
            Supplier<FileConfiguration> sharedData,
            Runnable saveData
    ) {
        this(
                plugin,
                gameId,
                sharedData,
                saveData,
                () -> true
        );
    }

    public GameTimerManager(
            JavaPlugin plugin,
            String gameId,
            Supplier<FileConfiguration> sharedData,
            Runnable saveData,
            BooleanSupplier runningCondition
    ) {
        this(plugin, gameId, sharedData, saveData, runningCondition, "timer.seconds", 0L);
    }

    public GameTimerManager(
            JavaPlugin plugin, String gameId,
            Supplier<FileConfiguration> sharedData, Runnable saveData,
            BooleanSupplier runningCondition, String timePath, long defaultSeconds
    ) {
        if (timePath == null || timePath.isBlank() || defaultSeconds < 0) {
            throw new IllegalArgumentException("Invalid timer storage settings.");
        }
        this.timePath = timePath;
        this.defaultSeconds = defaultSeconds;
        if ((sharedData == null) != (saveData == null)) {
            throw new IllegalArgumentException(
                    "Data source and save function must be provided together."
            );
        }

        if (runningCondition == null) {
            throw new IllegalArgumentException(
                    "Running condition cannot be null."
            );
        }

        this.plugin = plugin;
        this.gameId = gameId;
        this.sharedData = sharedData;
        this.saveData = saveData;
        this.runningCondition = runningCondition;
    }

    public void load() {

        elapsed = 0;

        if (sharedData != null) {
            seconds = sharedData.get().getLong(timePath, defaultSeconds);
            return;
        }

        file = new File(
                plugin.getDataFolder(),
                "games/" + gameId + "/gamedata.yml"
        );

        FileConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        seconds = config.getLong(
                timePath,
                defaultSeconds
        );
    }

    public void save() {
        if (sharedData != null) {
            FileConfiguration data = sharedData.get();

            if (data == null) return;

            data.set(timePath, seconds);
            saveData.run();
            return;
        }

        if (file == null) return;

        FileConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        config.set(
                timePath,
                seconds
        );

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not save timer: " + gameId,
                    e
            );
        }
    }

    public void resume() {

        if (task != null) return;

        if (mode == TimerMode.COUNT_DOWN && seconds <= 0) {
            return;
        }

        task = plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        this::tick,
                        20L,
                        20L
                );
    }

    private void tick() {

        if (!runningCondition.getAsBoolean()) {
            return;
        }

        switch (mode) {

            case COUNT_UP -> seconds++;

            case COUNT_DOWN -> {

                if (seconds <= 0) return;

                seconds--;

                if (seconds == 0) {
                    handleTimerEnd();
                    return;
                }
            }
        }

        if (sharedData != null) {
            sharedData.get().set(timePath, seconds);
        }

        if (++elapsed >= SAVE_INTERVAL_SECONDS) {
            elapsed = 0;
            save();
        }
    }

    private void handleTimerEnd() {

        seconds = 0L;
        elapsed = 0;

        pause();

        if (onTimerEnd != null) {
            onTimerEnd.run();
        }
    }

    public void pause() {
        if (task != null) {
            task.cancel();
            task = null;
        }

        save();
    }

    public void reset() {

        elapsed = 0;
        seconds = 0L;
        totalSeconds = 0L;

        pause();
    }

    public void prepareCountdown(long seconds) {

        if (seconds <= 0) {
            throw new IllegalArgumentException(
                    "Countdown duration must be greater than zero."
            );
        }

        if (isRunning()) {
            pause();
        }

        this.mode = TimerMode.COUNT_DOWN;
        this.seconds = seconds;
        this.totalSeconds = seconds;

        elapsed = 0;

        save();
    }

    public void setTime(long seconds) {

        long previous = this.seconds;

        this.seconds = Math.max(0L, seconds);

        if (mode == TimerMode.COUNT_DOWN
                && previous > 0
                && this.seconds == 0
                && isRunning()) {

            handleTimerEnd();
            return;
        }

        save();
    }

    public void addTime(long seconds) {

        if (seconds <= 0) return;

        setTime(Math.addExact(this.seconds, seconds));
    }

    public void removeTime(long seconds) {

        if (seconds <= 0) return;

        setTime(Math.max(0L, this.seconds - seconds));
    }

    public void setMode(TimerMode mode) {

        if (mode == null) {
            throw new IllegalArgumentException(
                    "Timer mode cannot be null."
            );
        }

        this.mode = mode;

        if (mode == TimerMode.COUNT_DOWN
                && seconds == 0
                && isRunning()) {
            pause();
        }
    }

    public TimerMode getMode() {
        return mode;
    }

    public boolean isForward() {
        return mode == TimerMode.COUNT_UP;
    }

    public boolean isCountdown() {
        return mode == TimerMode.COUNT_DOWN;
    }

    public void setOnTimerEnd(Runnable onTimerEnd) {
        this.onTimerEnd = onTimerEnd;
    }

    public boolean isRunning() {
        return task != null;
    }

    public boolean isTicking() {

        return isRunning()
                && runningCondition.getAsBoolean()
                && (isForward() || seconds > 0);
    }

    public long getSeconds() {
        return seconds;
    }

    public String getFormattedTime() {
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        if (days > 0) {
            return String.format(
                    "%dd %02dh %02dm %02ds",
                    days,
                    hours,
                    minutes,
                    secs
            );
        }

        if (hours > 0) {
            return String.format(
                    "%dh %02dm %02ds",
                    hours,
                    minutes,
                    secs
            );
        }

        if (minutes > 0) {
            return String.format(
                    "%dm %02ds",
                    minutes,
                    secs
            );
        }

        return String.format(
                "%ds",
                secs
        );
    }

    public void setTotalSeconds(long totalSeconds) {
        this.totalSeconds = Math.max(0L, totalSeconds);
    }

    public long getTotalSeconds() {
        return totalSeconds;
    }

    public double getProgress() {

        if (mode == TimerMode.COUNT_UP) {
            return 1.0;
        }

        if (totalSeconds <= 0) {
            return seconds > 0 ? 1.0 : 0.0;
        }

        return Math.clamp(
                (double) seconds / totalSeconds,
                0.0,
                1.0
        );
    }
}
