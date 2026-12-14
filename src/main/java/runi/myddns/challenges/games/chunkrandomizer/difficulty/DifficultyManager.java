package runi.myddns.challenges.games.chunkrandomizer.difficulty;

import org.bukkit.entity.EntityType;
import runi.myddns.challenges.games.chunkrandomizer.managers.DataManager;
import runi.myddns.challenges.games.chunkrandomizer.managers.GameSettingsManager;
import runi.myddns.challenges.games.chunkrandomizer.managers.GameSettingsManager.Difficulty;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.MobCategories.Category;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class DifficultyManager {

    private final GameSettingsManager settingsManager;
    private final DataManager dataManager;

    public DifficultyManager(
            GameSettingsManager settingsManager,
            DataManager dataManager
    ) {
        this.settingsManager = settingsManager;
        this.dataManager = dataManager;
    }

    // ============================================================
    // SCHWIERIGKEITSEINSTELLUNGEN
    // ============================================================

    private DifficultyProfile getProfile(Difficulty difficulty) {

        return switch (difficulty) {

            case EASY -> new DifficultyProfile(
                    EasyDifficulty.PASSIVE_CHANCE,
                    EasyDifficulty.MEDIUM_CHANCE,
                    EasyDifficulty.DANGEROUS_CHANCE,
                    EasyDifficulty.BOSS_CHANCE,
                    EasyDifficulty.PROGRESSIVE_RATE,
                    EasyDifficulty.MAX_DANGEROUS_CHANCE,
                    EasyDifficulty.BOSS_PROGRESSIVE_RATE,
                    EasyDifficulty.MAX_BOSS_CHANCE,
                    EasyDifficulty.FIXED_EXCLUSIONS,
                    EasyDifficulty.DEFAULT_EXCLUSIONS
            );

            case NORMAL -> new DifficultyProfile(
                    NormalDifficulty.PASSIVE_CHANCE,
                    NormalDifficulty.MEDIUM_CHANCE,
                    NormalDifficulty.DANGEROUS_CHANCE,
                    NormalDifficulty.BOSS_CHANCE,
                    NormalDifficulty.PROGRESSIVE_RATE,
                    NormalDifficulty.MAX_DANGEROUS_CHANCE,
                    NormalDifficulty.BOSS_PROGRESSIVE_RATE,
                    NormalDifficulty.MAX_BOSS_CHANCE,
                    NormalDifficulty.FIXED_EXCLUSIONS,
                    NormalDifficulty.DEFAULT_EXCLUSIONS
            );

            case HARD -> new DifficultyProfile(
                    HardDifficulty.PASSIVE_CHANCE,
                    HardDifficulty.MEDIUM_CHANCE,
                    HardDifficulty.DANGEROUS_CHANCE,
                    HardDifficulty.BOSS_CHANCE,
                    HardDifficulty.PROGRESSIVE_RATE,
                    HardDifficulty.MAX_DANGEROUS_CHANCE,
                    HardDifficulty.BOSS_PROGRESSIVE_RATE,
                    HardDifficulty.MAX_BOSS_CHANCE,
                    HardDifficulty.FIXED_EXCLUSIONS,
                    HardDifficulty.DEFAULT_EXCLUSIONS
            );
        };
    }

    // ============================================================
    // PROGRESSIVE SCHWIERIGKEIT
    // ============================================================

    public int getCompletedMobs() {
        return dataManager.getCompletedMobs();
    }

    public SpawnChances getSpawnChances() {

        DifficultyProfile profile =
                getProfile(settingsManager.getDifficulty());

        double passive = profile.passiveChance();
        double medium = profile.mediumChance();
        double dangerous = profile.dangerousChance();
        double boss = profile.bossChance();

        if (settingsManager.isProgressiveEnabled()) {

            int completedMobs = getCompletedMobs();

            // Steigerung der gefährlichen Gegner
            double dangerousIncrease = Math.min(
                    completedMobs * profile.progressiveRate(),
                    Math.max(
                            0,
                            profile.maxDangerousChance() - dangerous
                    )
            );

            // Steigerung der Boss-Mobs
            double bossIncrease = Math.min(
                    completedMobs * profile.bossProgressiveRate(),
                    Math.max(
                            0,
                            profile.maxBossChance() - boss
                    )
            );

            double totalIncrease =
                    dangerousIncrease + bossIncrease;

            // Verfügbare Prozentpunkte begrenzen
            double available = passive + medium;

            if (totalIncrease > available && totalIncrease > 0) {

                double factor = available / totalIncrease;

                dangerousIncrease *= factor;
                bossIncrease *= factor;

                totalIncrease =
                        dangerousIncrease + bossIncrease;
            }

            // Zuerst friedliche Mobs reduzieren
            double passiveReduction =
                    Math.min(passive, totalIncrease);

            passive -= passiveReduction;

            // Anschließend leichte Gegner reduzieren
            double mediumReduction = Math.min(
                    medium,
                    totalIncrease - passiveReduction
            );

            medium -= mediumReduction;

            dangerous += dangerousIncrease;
            boss += bossIncrease;
        }

        return new SpawnChances(
                passive,
                medium,
                dangerous,
                boss
        );
    }

    // ============================================================
    // MOB-AUSSCHLÜSSE
    // ============================================================

    public boolean isMobAllowed(EntityType type) {

        return isMobAllowed(
                settingsManager.getDifficulty(),
                type
        );
    }

    public boolean isMobAllowed(
            Difficulty difficulty,
            EntityType type
    ) {

        if (!MobCategories.isValidMob(type)) {
            return false;
        }

        DifficultyProfile profile =
                getProfile(difficulty);

        if (profile.fixedExclusions().contains(type)) {
            return false;
        }

        return !settingsManager.isMobExcluded(
                difficulty,
                type
        );
    }

    public List<EntityType> getAllowedMobs(Category category) {

        return getAllowedMobs(
                settingsManager.getDifficulty(),
                category
        );
    }

    public List<EntityType> getAllowedMobs(
            Difficulty difficulty,
            Category category
    ) {

        return MobCategories.getMobs(category)
                .stream()
                .filter(type -> isMobAllowed(difficulty, type))
                .toList();
    }

    public List<EntityType> getFixedExclusions(
            Difficulty difficulty
    ) {
        return getProfile(difficulty).fixedExclusions();
    }

    public List<EntityType> getDefaultExclusions(
            Difficulty difficulty
    ) {
        return getProfile(difficulty).defaultExclusions();
    }

    // ============================================================
    // ZUFÄLLIGEN MOB AUSWÄHLEN
    // ============================================================

    public EntityType selectRandomMob() {

        Difficulty difficulty =
                settingsManager.getDifficulty();

        SpawnChances chances = getSpawnChances();

        Map<Category, List<EntityType>> availableMobs =
                new EnumMap<>(Category.class);

        Map<Category, Double> weights =
                new EnumMap<>(Category.class);

        double totalChance = 0.0;

        for (Category category : Category.values()) {

            List<EntityType> mobs =
                    getAllowedMobs(difficulty, category);

            if (mobs.isEmpty()) continue;

            double chance = chances.getChance(category);

            if (chance <= 0) continue;

            availableMobs.put(category, mobs);
            weights.put(category, chance);

            totalChance += chance;
        }

        // Keine zulässige Kategorie verfügbar
        if (totalChance <= 0) {
            return null;
        }

        double random = ThreadLocalRandom.current()
                .nextDouble(totalChance);

        Category lastCategory = null;

        for (Category category : Category.values()) {

            Double weight = weights.get(category);

            if (weight == null) continue;

            lastCategory = category;

            if (random < weight) {

                return selectFromList(
                        availableMobs.get(category)
                );
            }

            random -= weight;
        }

        // Absicherung gegen Rundungsfehler
        return lastCategory == null
                ? null
                : selectFromList(
                availableMobs.get(lastCategory)
        );
    }

    private EntityType selectFromList(List<EntityType> mobs) {

        if (mobs == null || mobs.isEmpty()) {
            return null;
        }

        return mobs.get(
                ThreadLocalRandom.current()
                        .nextInt(mobs.size())
        );
    }

    // ============================================================
    // DATENSTRUKTUREN
    // ============================================================

    private record DifficultyProfile(
            double passiveChance,
            double mediumChance,
            double dangerousChance,
            double bossChance,
            double progressiveRate,
            double maxDangerousChance,
            double bossProgressiveRate,
            double maxBossChance,
            List<EntityType> fixedExclusions,
            List<EntityType> defaultExclusions
    ) {
    }

    public record SpawnChances(
            double passive,
            double medium,
            double dangerous,
            double boss
    ) {

        public double getChance(Category category) {

            return switch (category) {

                case PASSIVE -> passive;

                case MEDIUM -> medium;

                case DANGEROUS -> dangerous;

                case BOSS -> boss;
            };
        }
    }
}