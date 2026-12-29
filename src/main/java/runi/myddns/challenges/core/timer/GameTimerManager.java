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

    private static final int SAVE_INTERVAL_SECONDS = 10;
    private final JavaPlugin plugin;
    private final String gameId;
    private final Supplier<FileConfiguration> sharedData;
    private final Runnable saveData;
    private final BooleanSupplier runningCondition;
    private int elapsed;

    private File file;
    private long seconds;
    private BukkitTask task;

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
            seconds = sharedData.get().getLong("timer.seconds", 0L);
            return;
        }

        file = new File(
                plugin.getDataFolder(),
                "games/" + gameId + "/gamedata.yml"
        );

        FileConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        seconds = config.getLong(
                "timer.seconds",
                0L
        );
    }

    public void save() {
        if (sharedData != null) {
            FileConfiguration data = sharedData.get();

            if (data == null) return;

            data.set("timer.seconds", seconds);
            saveData.run();
            return;
        }

        if (file == null) return;

        FileConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        config.set(
                "timer.seconds",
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

        seconds++;

        if (sharedData != null) {
            sharedData.get().set("timer.seconds", seconds);
        }

        if (++elapsed >= SAVE_INTERVAL_SECONDS) {
            elapsed = 0;
            save();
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
        pause();
        elapsed = 0;
        seconds = 0L;
        save();
    }

    @SuppressWarnings("unused")
    public boolean isRunning() {
        return task != null;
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
}
