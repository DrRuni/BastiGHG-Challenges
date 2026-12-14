package runi.myddns.challenges.games.chunkrandomizer.difficulty;

import org.bukkit.entity.EntityType;

import java.util.List;

public final class NormalDifficulty {

    // Spawnwahrscheinlichkeiten in Prozent
    public static final double PASSIVE_CHANCE = 40.0;
    public static final double MEDIUM_CHANCE = 45.0;
    public static final double DANGEROUS_CHANCE = 12.0;
    public static final double BOSS_CHANCE = 3.0;

    // Progressive Schwierigkeit
    public static final double PROGRESSIVE_RATE = 1.0;
    public static final double MAX_DANGEROUS_CHANCE = 45.0;

    // Progressive Boss-Schwierigkeit
    public static final double BOSS_PROGRESSIVE_RATE = 0.2;
    public static final double MAX_BOSS_CHANCE = 15.0;

    // Dauerhaft ausgeschlossene Challenge-Mobs
    public static final List<EntityType> FIXED_EXCLUSIONS = List.of();

    // Standardmäßig ausgeschlossene Mobs (änderbar im GUI)
    public static final List<EntityType> DEFAULT_EXCLUSIONS = List.of(
            EntityType.ENDER_DRAGON
    );

    private NormalDifficulty() {
    }
}