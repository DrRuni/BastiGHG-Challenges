
package runi.myddns.challenges.core.world;

import org.bukkit.World;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import java.util.List;

public final class GamePortalRouter {

    private static final List<PortalRoute> ROUTES = List.of(

            // MobArmyBattle - Team Rot
            new PortalRoute(
                    GameWorldDefinition.MOB_ARMY_ROT,
                    GameWorldDefinition.MOB_ARMY_ROT_NETHER,
                    null,
                    8.0
            ),

            // MobArmyBattle - Team Blau
            new PortalRoute(
                    GameWorldDefinition.MOB_ARMY_BLAU,
                    GameWorldDefinition.MOB_ARMY_BLAU_NETHER,
                    null,
                    8.0
            ),

            // LevelBorder
            new PortalRoute(
                    GameWorldDefinition.LEVEL_BORDER_OVERWORLD,
                    GameWorldDefinition.LEVEL_BORDER_NETHER,
                    GameWorldDefinition.LEVEL_BORDER_END,
                    1.0
            ),

            // LevelBlock
            new PortalRoute(
                    GameWorldDefinition.LEVEL_BLOCK_OVERWORLD,
                    GameWorldDefinition.LEVEL_BLOCK_NETHER,
                    GameWorldDefinition.LEVEL_BLOCK_END,
                    8.0
            ),

            // ChunkRandomizer
            new PortalRoute(
                    GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD,
                    GameWorldDefinition.CHUNK_RANDOMIZER_NETHER,
                    GameWorldDefinition.CHUNK_RANDOMIZER_END,
                    8.0
            )
    );

    public record PortalRoute(
            GameWorldDefinition overworld,
            GameWorldDefinition nether,
            GameWorldDefinition end,
            double netherScale
    ) {
    }

    public record PortalDestination(
            GameWorldDefinition world,
            double coordinateScale
    ) {
    }

    public boolean isPortalWorld(World world) {
        if (world == null) return false;

        for (PortalRoute route : ROUTES) {
            if (matches(world, route.overworld())
                    || matches(world, route.nether())
                    || matches(world, route.end())) {
                return true;
            }
        }

        return false;
    }

    public boolean isGameWorld(World world, String gameId) {
        if (world == null || gameId == null) return false;

        for (PortalRoute route : ROUTES) {
            if (belongsToGame(world, route.overworld(), gameId)
                    || belongsToGame(world, route.nether(), gameId)
                    || belongsToGame(world, route.end(), gameId)) {
                return true;
            }
        }

        return false;
    }

    public PortalDestination resolve(
            World source,
            TeleportCause cause
    ) {
        if (source == null || cause == null) return null;

        for (PortalRoute route : ROUTES) {

            if (cause == TeleportCause.NETHER_PORTAL) {

                if (matches(source, route.overworld())) {
                    return new PortalDestination(
                            route.nether(),
                            1.0 / route.netherScale()
                    );
                }

                if (matches(source, route.nether())) {
                    return new PortalDestination(
                            route.overworld(),
                            route.netherScale()
                    );
                }
            }

            if (cause == TeleportCause.END_PORTAL
                    && route.end() != null) {

                if (matches(source, route.overworld())) {
                    return new PortalDestination(
                            route.end(), 1.0
                    );
                }

                if (matches(source, route.end())) {
                    return new PortalDestination(
                            route.overworld(), 1.0
                    );
                }
            }
        }

        return null;
    }

    private boolean matches(
            World world,
            GameWorldDefinition definition
    ) {
        return world != null
                && definition != null
                && world.getName().equalsIgnoreCase(
                definition.worldName()
        );
    }

    private boolean belongsToGame(
            World world,
            GameWorldDefinition definition,
            String gameId
    ) {
        return matches(world, definition)
                && definition.gameId().equalsIgnoreCase(gameId);
    }
}
