
package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.world.GameWorldDefinition;

public class StartManager {

    private final ChallengeMain plugin;
    private final BorderManager borderManager;

    private boolean started = false;

    public StartManager(
            ChallengeMain plugin,
            BorderManager borderManager
    ) {
        this.plugin = plugin;
        this.borderManager = borderManager;
    }

    public boolean start(Player initiator) {

        var language = plugin.getLanguageManager()
                .forGroup("chunkrandomizer");

        if (initiator == null || !initiator.isOnline()) {
            return false;
        }

        if (started) {
            initiator.sendMessage(
                    language.getComponent("start-manager.already-started")
            );
            return false;
        }

        World world = initiator.getWorld();

        if (!world.getName().equals(
                GameWorldDefinition.CHUNK_RANDOMIZER_OVERWORLD.worldName()
        ) && !world.getName().equals(
                GameWorldDefinition.CHUNK_RANDOMIZER_NETHER.worldName()
        )) {
            initiator.sendMessage(
                    language.getComponent("start-manager.invalid-world")
            );
            return false;
        }

        Location startLocation = initiator.getLocation().clone();

        borderManager.createBorder(initiator);

        started = true;

        int teleported = 0;


        for (Player player : Bukkit.getOnlinePlayers()) {

            if (player.equals(initiator)) {
                continue;
            }

            if (!plugin.getGameWorldManager()
                    .isGamePlayer(player, "chunkrandomizer")) {
                continue;
            }

            if (player.teleport(startLocation.clone())) {
                teleported++;
            }
        }


        plugin.getGameStateManager().setStarted(true);

        initiator.sendMessage(
                language.getComponent(
                        "start-manager.started",
                        "players",
                        teleported + 1
                )
        );

        plugin.getLogger().info(
                "ChunkRandomizer gestartet | Spieler: "
                        + (teleported + 1)
                        + " | Welt: "
                        + startLocation.getWorld().getName()
                        + " | Chunk: "
                        + (startLocation.getBlockX() >> 4)
                        + ","
                        + (startLocation.getBlockZ() >> 4)
        );

        return true;
    }

    public boolean restore(DataManager dataManager) {

        if (started || dataManager == null || !dataManager.isStarted()) {
            return false;
        }

        FileConfiguration data = dataManager.getData();
        if (data == null) return false;

        boolean borderActive = data.getBoolean("border.active", false);

        if (borderActive) {

            String worldName = data.getString("border.world", "");
            World world = Bukkit.getWorld(worldName);

            if (world == null || !plugin.getGameWorldManager()
                    .isGameWorld(world, "chunkrandomizer")) {

                plugin.getLogger().warning(
                        "ChunkRandomizer: Gespeicherte Spielwelt nicht gefunden: "
                                + worldName
                );
                return false;
            }

            double centerX = data.getDouble("border.center.x");
            double centerZ = data.getDouble("border.center.z");
            double size = data.getDouble("border.size", 16.0);

            if (!borderManager.restoreBorder(
                    world,
                    centerX,
                    centerZ,
                    size
            )) {
                plugin.getLogger().warning(
                        "ChunkRandomizer: WorldBorder konnte nicht wiederhergestellt werden."
                );
                return false;
            }
        }

        started = true;
        plugin.getGameStateManager().setStarted(true);

        plugin.getLogger().info(
                borderActive
                        ? "ChunkRandomizer: Laufende Mob-Runde wiederhergestellt."
                        : "ChunkRandomizer: Event fortgesetzt - Border bereits freigegeben."
        );

        return true;
    }

    public void stop() {
        borderManager.removeBorder();
        started = false;

        plugin.getGameStateManager().setStarted(false);
    }

    public boolean isStarted() {
        return started;
    }
}