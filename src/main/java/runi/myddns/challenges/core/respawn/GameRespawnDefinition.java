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

    public interface CustomSource {

        org.bukkit.Location resolveRespawn(
                org.bukkit.event.player.PlayerRespawnEvent event
        );
    }

    public interface BorderSource {

        boolean isBorderActive();

        org.bukkit.Location borderCenter();

        String respawnRevision();

        default org.bukkit.Location bedSpawn(
                org.bukkit.event.player.PlayerRespawnEvent event
        ) {

            return event.isBedSpawn()
                    ? event.getRespawnLocation()
                    : null;
        }
    }

    public enum RespawnMode {
        CUSTOM,
        WORLD_SPAWN,
        BORDER_CENTER,
        START_LOCATION,
        LAST_ACTIVE_CHUNK
    }

    public enum RespawnDataSource {
        WORLD,
        GAME_DATA
    }

    public boolean usesRevision() {

        return respawnMode == RespawnMode.BORDER_CENTER
                || respawnMode == RespawnMode.START_LOCATION;
    }

    // ============================================================
    // MOB ARMY BATTLE
    // ============================================================

    public static final GameRespawnDefinition MOB_ARMY_BATTLE =
            new GameRespawnDefinition(
                    "mobarmybattle",
                    true,  // Zentrale Respawn-Verwaltung
                    true,  // Bett-Respawn
                    true,  // Anker-Respawn
                    RespawnMode.CUSTOM,
                    RespawnDataSource.GAME_DATA,
                    GameWorldDefinition.MOB_ARMY_LOBBY,
                    false  // Individuelle Spawn-Berechnung
            );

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
    // LEVEL BLOCK
    // ============================================================

    public static final GameRespawnDefinition LEVEL_BLOCK =
            new GameRespawnDefinition(
                    "levelblock",
                    true,  // Zentrale Respawn-Verwaltung
                    true,  // Bett-Respawn
                    true,  // Anker-Respawn
                    RespawnMode.START_LOCATION,
                    RespawnDataSource.GAME_DATA,
                    GameWorldDefinition.LEVEL_BLOCK_OVERWORLD,
                    false  // Gespeicherte Startposition verwenden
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
                    MOB_ARMY_BATTLE,
                    LEVEL_BORDER,
                    LEVEL_BLOCK,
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