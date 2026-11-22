package runi.myddns.challenges.core.player;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.world.GameWorldDefinition;

public class PlayerGameDataListener implements Listener {

    private final ChallengeMain plugin;
    private final PlayerGameDataManager playerGameDataManager;

    public PlayerGameDataListener(
            ChallengeMain plugin
    ) {

        this.plugin = plugin;

        this.playerGameDataManager =
                plugin.getPlayerGameDataManager();
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )

    @SuppressWarnings("unused")
    public void onTeleport(
            PlayerTeleportEvent event
    ) {
        if (event.getFrom()
                .getWorld()
                .equals(
                        event.getTo().getWorld()
                )) {
            return;
        }

        Player player =
                event.getPlayer();

        String oldGameId =
                getGameId(
                        event.getFrom()
                                .getWorld()
                );

        String newGameId =
                getGameId(
                        event.getTo()
                                .getWorld()
                );

        if (oldGameId == null) {
            return;
        }

        if (oldGameId.equalsIgnoreCase(
                newGameId
        )) {
            return;
        }

        playerGameDataManager
                .savePlayerData(
                        player,
                        oldGameId
                );
    }

    @SuppressWarnings("unused")
    @EventHandler
    public void onWorldChange(
            PlayerChangedWorldEvent event
    ) {

        Player player =
                event.getPlayer();

        String oldGameId =
                getGameId(
                        event.getFrom()
                );

        String newGameId =
                getGameId(
                        player.getWorld()
                );

        if (oldGameId == null
                && newGameId == null) {
            return;
        }

        if (oldGameId != null
                && oldGameId.equalsIgnoreCase(
                newGameId
        )) {

            return;
        }

        if (newGameId == null) {
            playerGameDataManager.clearPotionEffects(player);
            plugin.getNightVisionManager().clearTracking(player);
            return;
        }

        plugin.getNightVisionManager().clearTracking(player);

        if (playerGameDataManager
                .hasPlayerData(
                        player.getUniqueId(),
                        newGameId
                )) {

            playerGameDataManager
                    .loadPlayerData(
                            player,
                            newGameId,
                            false
                    );

        } else {

            playerGameDataManager
                    .clearPlayerState(
                            player
                    );
        }
        applyGameSettings(player, newGameId);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {

        if (event.getRespawnReason()
                == PlayerRespawnEvent.RespawnReason.END_PORTAL) {
            return;
        }

        Player player = event.getPlayer();

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {

            if (!player.isOnline()) return;

            plugin.getNightVisionManager().clearTracking(player);

            String gameId = getGameId(player.getWorld());

            if (gameId == null) return;

            applyGameSettings(player, gameId);

        }, 1L);
    }

    @SuppressWarnings("unused")
    @EventHandler
    public void onQuit(
            PlayerQuitEvent event
    ) {

        Player player =
                event.getPlayer();

        String gameId =
                getGameId(
                        player.getWorld()
                );

        if (gameId == null) {
            plugin.getNightVisionManager().clearTracking(player);
            return;
        }

        playerGameDataManager
                .savePlayerData(
                        player,
                        gameId
                );

        plugin.getNightVisionManager().clearTracking(player);
    }

    @SuppressWarnings("unused")
    @EventHandler
    public void onJoin(
            PlayerJoinEvent event
    ) {

        Player player =
                event.getPlayer();

        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {

                            if (!player.isOnline()) {
                                return;
                            }

                            String gameId =
                                    getGameId(
                                            player.getWorld()
                                    );

                            if (gameId == null) {
                                plugin.getNightVisionManager().clearTracking(player);
                                return;
                            }

                            plugin.getNightVisionManager().clearTracking(player);

                            if (playerGameDataManager
                                    .hasPlayerData(
                                            player.getUniqueId(),
                                            gameId
                                    )) {

                                playerGameDataManager
                                        .loadPlayerData(
                                                player,
                                                gameId,
                                                false
                                        );

                            } else {

                                playerGameDataManager
                                        .clearPlayerState(
                                                player
                                        );
                            }

                            applyGameSettings(player, gameId);

                        },
                        2L
                );
    }

    private String getGameId(
            World world
    ) {

        if (world == null) {
            return null;
        }

        for (GameWorldDefinition definition
                : GameWorldDefinition.ALL) {

            if (definition.worldName()
                    .equalsIgnoreCase(
                            world.getName()
                    )) {

                return definition.gameId();
            }
        }

        return null;
    }

    private void applyGameSettings(Player player, String gameId) {
        if (gameId == null) return;

        ChallengeGame game = plugin.getGameManager().getGame(gameId);

        if (game == null || !game.isLoaded()) return;

        game.getWorldSettingsManager().applyPlayerSettings(player);
    }
}