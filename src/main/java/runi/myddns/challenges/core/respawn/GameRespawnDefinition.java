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

    public interface BorderSource {

        boolean isBorderActive();

        org.bukkit.Location borderCenter();

        String respawnRevision();
    }

    public enum RespawnMode {
        WORLD_SPAWN,
        BORDER_CENTER,
        LAST_ACTIVE_CHUNK
    }

    public enum RespawnDataSource {
        WORLD,
        GAME_DATA
    }

    // ============================================================
    // LEVEL BORDER
    // ============================================================

    public static final GameRespawnDefinition LEVEL_BORDER =
            new GameRespawnDefinition(
                    "levelborder",
                    true,  // Zentrale Respawn-Verwaltung
                    true,  // Bett-Respawn
                    true,  // Anker-Respawn
                    RespawnMode.BORDER_CENTER,
                    RespawnDataSource.GAME_DATA,
                    GameWorldDefinition.LEVEL_BORDER_OVERWORLD,
                    false  // Bisheriges Spawnverhalten beibehalten
            );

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
                    LEVEL_BORDER,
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