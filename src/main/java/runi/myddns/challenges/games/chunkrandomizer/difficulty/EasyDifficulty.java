package runi.myddns.challenges.games.chunkrandomizer.difficulty;

import org.bukkit.entity.EntityType;

import java.util.List;

public final class EasyDifficulty {

    // Spawnwahrscheinlichkeiten in Prozent
    public static final double PASSIVE_CHANCE = 70.0;
    public static final double MEDIUM_CHANCE = 25.0;
    public static final double DANGEROUS_CHANCE = 4.0;
    public static final double BOSS_CHANCE = 1.0;

    // Progressive Schwierigkeit
    public static final double PROGRESSIVE_RATE = 0.5;
    public static final double MAX_DANGEROUS_CHANCE = 25.0;

    // Progressive Boss-Schwierigkeit
    public static final double BOSS_PROGRESSIVE_RATE = 0.1;
    public static final double MAX_BOSS_CHANCE = 5.0;

    // Dauerhaft ausgeschlossene Challenge-Mobs
    public static final List<EntityType> FIXED_EXCLUSIONS = List.of(
            EntityType.ENDER_DRAGON
    );

    // Standardmäßig ausgeschlossene Mobs (änderbar im GUI)
    public static final List<EntityType> DEFAULT_EXCLUSIONS = List.of(
            EntityType.WITHER,
            EntityType.WARDEN
    );

    private EasyDifficulty() {
    }
}