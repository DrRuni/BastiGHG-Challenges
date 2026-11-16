
package runi.myddns.challenges.core.world;

import org.bukkit.World;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public final class GamePortalWorldResolver {

    private GamePortalWorldResolver() {
    }

    public static boolean isManagedWorld(World world) {
        return definitionOf(world) != null;
    }

    public static GameWorldDefinition definitionOf(World world) {
        if (world == null) return null;

        for (GameWorldDefinition definition : GameWorldDefinition.ALL) {
            if (definition.worldName().equalsIgnoreCase(world.getName())) {
                return definition;
            }
        }

        return null;
    }

    public static GameWorldDefinition resolve(
            World source,
            TeleportCause cause
    ) {
        GameWorldDefinition definition = definitionOf(source);
        if (definition == null) return null;

        String game = definition.gameId();
        String worldId = definition.worldId();

        if (cause == TeleportCause.END_PORTAL) {
            // MAB besitzt keine End-Welten.
            if (game.equals("mobarmybattle")
                    || game.equals("core")) {
                return null;
            }

            return switch (worldId) {
                case "overworld" -> find(game, "end");
                case "end" -> find(game, "overworld");
                default -> null;
            };
        }

        if (cause != TeleportCause.NETHER_PORTAL) {
            return null;
        }

        if (game.equals("mobarmybattle")) {
            // Arena und MAB-Lobby bleiben ausgeschlossen.
            return switch (worldId) {
                case "rot" -> find(game, "rot_nether");
                case "rot_nether" -> find(game, "rot");
                case "blau" -> find(game, "blau_nether");
                case "blau_nether" -> find(game, "blau");
                default -> null;
            };
        }

        if (game.equals("core")) return null;

        return switch (worldId) {
            case "overworld" -> find(game, "nether");
            case "nether" -> find(game, "overworld");
            default -> null;
        };
    }

    public static double netherScale(World source) {
        GameWorldDefinition definition = definitionOf(source);
        if (definition == null) return 1.0;

        // LevelBorder verwendet bewusst 1:1.
        if (definition.gameId().equals("levelborder")) {
            return 1.0;
        }

        return definition.environment() == World.Environment.NETHER
                ? 8.0
                : 1.0 / 8.0;
    }

    private static GameWorldDefinition find(
            String gameId,
            String worldId
    ) {
        for (GameWorldDefinition definition : GameWorldDefinition.ALL) {
            if (definition.gameId().equals(gameId)
                    && definition.worldId().equals(worldId)) {
                return definition;
            }
        }

        return null;
    }
}

