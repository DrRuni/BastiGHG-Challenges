package runi.myddns.challenges.games.chunkrandomizer.listeners;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;

import java.time.Duration;

public class PlayerListener implements Listener {

    private final ChunkRandomizerGame game;

    public PlayerListener(ChunkRandomizerGame game) {
        this.game = game;
    }

    public void showWelcomeSequence(Player player) {

        if (!player.isOnline() || !isGamePlayer(player)) return;

        var language = game.getLanguageManager();
        player.sendMessage("");

        player.sendMessage(
                language.getComponent("player-listener.welcome.name")
                        .color(TextColor.color(0xFF8800))
        );

        player.sendMessage(
                language.getComponent("player-listener.welcome.message")
        );

        player.sendMessage("");

        Bukkit.getScheduler().runTaskLater(
                game.getPlugin(),
                () -> {

                    if (!player.isOnline() || !isGamePlayer(player)) {
                        return;
                    }

                    player.playSound(
                            player.getLocation(),
                            Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                            0.35f,
                            1.2f
                    );

                    Component title = language.getComponent("player-listener.welcome.name")
                            .color(TextColor.color(0xFF8800));

                    player.showTitle(
                            Title.title(
                                    title,
                                    Component.empty(),
                                    Title.Times.times(
                                            Duration.ofMillis(1000),
                                            Duration.ofSeconds(2),
                                            Duration.ofMillis(800)
                                    )
                            )
                    );
                },
                40L
        );
    }

    private boolean isGamePlayer(Player player) {
        return player != null
                && isGameWorld(player.getWorld());
    }

    private boolean isGameWorld(World world) {
        return world != null
                && game.getPlugin()
                .getGameWorldManager()
                .isGameWorld(world, game.getId());
    }
}

