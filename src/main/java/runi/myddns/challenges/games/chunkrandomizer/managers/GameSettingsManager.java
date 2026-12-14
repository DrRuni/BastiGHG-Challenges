package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.EasyDifficulty;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.NormalDifficulty;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.HardDifficulty;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public final class GameSettingsManager {

    private static final String SETTINGS_PATH = "game-settings";
    private static final String EXCLUSIONS_PATH =
            SETTINGS_PATH + ".excluded-mobs";

    public enum Difficulty {
        EASY,
        NORMAL,
        HARD
    }

    private final ChallengeMain plugin;
    private final File file;

    private Difficulty difficulty = Difficulty.NORMAL;
    private boolean progressiveEnabled = false;

    private final Map<Difficulty, List<String>> excludedMobs =
            new EnumMap<>(Difficulty.class);

    public GameSettingsManager(ChallengeMain plugin) {

        this.plugin = plugin;

        this.file = new File(
                plugin.getDataFolder(),
                "games/chunkrandomizer/gamesettings.yml"
        );

        for (Difficulty value : Difficulty.values()) {
            excludedMobs.put(value, getDefaultExclusions(value));
        }
    }

    // ============================================================
    // EINSTELLUNGEN LADEN
    // ============================================================

    public void load() {

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        String value = config.getString(
                SETTINGS_PATH + ".difficulty",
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
                SETTINGS_PATH + ".progressive-difficulty",
                false
        );

        loadExcludedMobs(config);
    }

    private void loadExcludedMobs(YamlConfiguration config) {

        excludedMobs.clear();

        // Alte gemeinsame Ausschlussliste berücksichtigen
        List<String> legacyExclusions =
                config.getStringList(EXCLUSIONS_PATH);

        boolean updateRequired = false;

        for (Difficulty value : Difficulty.values()) {

            String path = getExclusionPath(value);

            List<String> mobs;

            if (config.isList(path)) {

                mobs = new ArrayList<>(
                        config.getStringList(path)
                );

            } else {

                mobs = getDefaultExclusions(value);

                for (String mob : legacyExclusions) {

                    if (!mobs.contains(mob)) {
                        mobs.add(mob);
                    }
                }

                updateRequired = true;
            }

            excludedMobs.put(value, mobs);
        }

        if (updateRequired) {
            save();
        }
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
                    SETTINGS_PATH + ".difficulty",
                    difficulty.name()
            );

            config.set(
                    SETTINGS_PATH + ".progressive-difficulty",
                    progressiveEnabled
            );

            // Alte Listenstruktur entfernen
            if (config.isList(EXCLUSIONS_PATH)) {
                config.set(EXCLUSIONS_PATH, null);
            }

            for (Difficulty value : Difficulty.values()) {

                config.set(
                        getExclusionPath(value),
                        getExcludedMobs(value)
                );
            }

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
    // STANDARDWERTE
    // ============================================================

    private List<String> getDefaultExclusions(
            Difficulty difficulty
    ) {

        List<EntityType> defaults = switch (difficulty) {

            case EASY -> EasyDifficulty.DEFAULT_EXCLUSIONS;

            case NORMAL -> NormalDifficulty.DEFAULT_EXCLUSIONS;

            case HARD -> HardDifficulty.DEFAULT_EXCLUSIONS;
        };

        return new ArrayList<>(
                defaults.stream()
                        .map(EntityType::name)
                        .toList()
        );
    }

    private String getExclusionPath(Difficulty difficulty) {

        return EXCLUSIONS_PATH + "."
                + difficulty.name().toLowerCase(Locale.ROOT);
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

        return getExcludedMobs(difficulty);
    }

    public List<String> getExcludedMobs(Difficulty difficulty) {

        return List.copyOf(
                excludedMobs.getOrDefault(
                        difficulty,
                        List.of()
                )
        );
    }

    public boolean isMobExcluded(EntityType type) {

        return isMobExcluded(difficulty, type);
    }

    public boolean isMobExcluded(
            Difficulty difficulty,
            EntityType type
    ) {

        return getExcludedMobs(difficulty)
                .stream()
                .anyMatch(name ->
                        name.equalsIgnoreCase(type.name())
                );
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

    public void setExcludedMobs(List<String> mobs) {

        setExcludedMobs(difficulty, mobs);
    }

    public void setExcludedMobs(
            Difficulty difficulty,
            List<String> mobs
    ) {

        excludedMobs.put(
                difficulty,
                new ArrayList<>(mobs)
        );

        save();
    }

    // ============================================================
    // MOB-AUSSCHLÜSSE UMSCHALTEN
    // ============================================================

    public void toggleExcludedMob(EntityType type) {

        toggleExcludedMob(difficulty, type);
    }

    public void toggleExcludedMob(
            Difficulty difficulty,
            EntityType type
    ) {

        List<String> mobs = excludedMobs.computeIfAbsent(
                difficulty,
                this::getDefaultExclusions
        );

        if (isMobExcluded(difficulty, type)) {

            mobs.removeIf(name ->
                    name.equalsIgnoreCase(type.name())
            );

        } else {

            mobs.add(type.name());
        }

        save();
    }
}