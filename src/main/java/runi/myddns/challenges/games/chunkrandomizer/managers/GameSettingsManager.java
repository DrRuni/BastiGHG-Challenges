package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import runi.myddns.challenges.ChallengeMain;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public final class GameSettingsManager {

    public enum Difficulty {
        EASY,
        NORMAL,
        HARD
    }

    private final ChallengeMain plugin;
    private final File file;

    private Difficulty difficulty = Difficulty.NORMAL;
    private boolean progressiveEnabled = false;
    private List<String> excludedMobs = new ArrayList<>();

    public GameSettingsManager(ChallengeMain plugin) {

        this.plugin = plugin;

        this.file = new File(
                plugin.getDataFolder(),
                "games/chunkrandomizer/gamesettings.yml"
        );
    }

    // ============================================================
    // EINSTELLUNGEN LADEN
    // ============================================================

    public void load() {

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        String value = config.getString(
                "game-settings.difficulty",
                "NORMAL"
        );

        try {
            difficulty = Difficulty.valueOf(
                    value.toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException ex) {
            difficulty = Difficulty.NORMAL;
        }

        progressiveEnabled = config.getBoolean(
                "game-settings.progressive-difficulty",
                false
        );

        excludedMobs = new ArrayList<>(
                config.getStringList("game-settings.excluded-mobs")
        );
    }

    // ============================================================
    // EINSTELLUNGEN SPEICHERN
    // ============================================================

    public void save() {

        YamlConfiguration config =
                new YamlConfiguration();

        try {

            if (file.exists()) {
                config.load(file);
            }

            config.set(
                    "game-settings.difficulty",
                    difficulty.name()
            );

            config.set(
                    "game-settings.progressive-difficulty",
                    progressiveEnabled
            );

            config.set(
                    "game-settings.excluded-mobs",
                    excludedMobs
            );

            config.save(file);

        } catch (Exception ex) {

            plugin.getLogger().log(
                    Level.SEVERE,
                    "ChunkRandomizer: GameSettings konnten nicht gespeichert werden!",
                    ex
            );
        }
    }

    // ============================================================
    // GETTER
    // ============================================================

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public boolean isProgressiveEnabled() {
        return progressiveEnabled;
    }

    public List<String> getExcludedMobs() {
        return List.copyOf(excludedMobs);
    }

    // ============================================================
    // SETTER
    // ============================================================

    public void setDifficulty(Difficulty difficulty) {

        this.difficulty = difficulty;
        save();
    }

    public void setProgressiveEnabled(boolean enabled) {

        this.progressiveEnabled = enabled;
        save();
    }

    public void setExcludedMobs(List<String> excludedMobs) {

        this.excludedMobs = new ArrayList<>(excludedMobs);
        save();
    }
}
