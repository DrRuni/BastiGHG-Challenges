package runi.myddns.challenges.core.respawn;

import runi.myddns.challenges.core.world.GameWorldDefinition;

import java.util.List;

public record GameRespawnDefinition(
        String gameId,
        boolean enabled,
        boolean allowBedRespawn,
        boolean allowAnchorRespawn,
        RespawnMode respawnMode,
        RespawnDataSource dataSource,
        GameWorldDefinition fallbackWorld,
        boolean findSafeLocation
) {

    public enum RespawnMode {
        WORLD_SPAWN,
        LAST_ACTIVE_CHUNK
    }

    public enum RespawnDataSource {
        WORLD,
        GAME_DATA
    }

    // ============================================================
    // CHUNK RANDOMIZER
    // ============================================================

    public static final GameRespawnDefinition CHUNK_RANDOMIZER =
            new GameRespawnDefinition(
                    "chunkrandomizer",
                    true,  // Zentrale Respawn-Verwaltung
                    false, // Bett-Respawn
                    false, // Anker-Respawn
                    RespawnMode.LAST_ACTIVE_CHUNK,
                    RespawnDataSource.GAME_DATA,
                    GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD,
                    true   // Sichere Spawnposition suchen
            );

    // ============================================================
    // REGISTRIERTE GAMES
    // ============================================================

    public static final List<GameRespawnDefinition> ALL =
            List.of(
                    CHUNK_RANDOMIZER
            );

    public static GameRespawnDefinition getDefinition(String gameId) {

        if (gameId == null) return null;

        return ALL.stream()
                .filter(definition ->
                        definition.gameId().equalsIgnoreCase(gameId))
                .filter(GameRespawnDefinition::enabled)
                .findFirst()
                .orElse(null);
    }
}