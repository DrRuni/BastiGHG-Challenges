
package runi.myddns.challenges.games.chunkrandomizer.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.utils.ResetMessageUtil;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;

import java.util.List;

public class ChunkRandomizerCommand implements CommandExecutor, TabCompleter {

    private final ChallengeMain plugin;
    private final ChunkRandomizerGame game;

    public ChunkRandomizerCommand(
            ChallengeMain plugin,
            ChunkRandomizerGame game
    ) {
        this.plugin = plugin;
        this.game = game;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        var language = game.getLanguageManager();

        if (!(sender instanceof Player player)) {
            sender.sendMessage(language.getComponent("commands.chunkrandomizer.player-only"));
            return true;
        }

        if (!player.hasPermission("chunkrandomizer.admin")) {
            player.sendMessage(language.getComponent("commands.chunkrandomizer.no-permission"));
            return true;
        }

        if (!game.isLoaded()) {
            player.sendMessage(language.getComponent("commands.chunkrandomizer.not-loaded"));
            return true;
        }

        if (args.length == 0
                || !args[0].equalsIgnoreCase("reset")
                || args.length > 2) {

            player.sendMessage(language.getComponent("commands.chunkrandomizer.help.title"));
            player.sendMessage(language.getComponent("commands.chunkrandomizer.help.reset"));
            player.sendMessage(language.getComponent("commands.chunkrandomizer.help.reset-world"));
            return true;
        }

        if (args.length == 2
                && !args[1].equalsIgnoreCase("gamedata")) {

            if (!args[1].equalsIgnoreCase("world")) {
                player.sendMessage(language.getComponent("commands.chunkrandomizer.unknown"));
                return true;
            }

            plugin.getVoteManager().startVote(
                    game.getDisplayName(),
                    plugin.getLanguageManager()
                            .get("reset-management.chunkrandomizer.world.name"),
                    () -> plugin.getGameResetManager()
                            .resetWorlds(game)
            );

            return true;
        }

        plugin.getVoteManager().startVote(
                game.getDisplayName(),
                plugin.getLanguageManager()
                        .get("reset-management.chunkrandomizer.player.name"),
                () -> {

                    ResetMessageUtil.start(language,
                            "reset-messages.player.title",
                            "reset-messages.player.starting");

                    game.resetGameDataKeepingChunks();

                    ResetMessageUtil.finish(language,
                            "reset-messages.player.finished",
                            "reset-messages.player.details");
                }
        );

        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {

        if (!sender.hasPermission("chunkrandomizer.admin")
                || !game.isLoaded()) {
            return List.of();
        }

        if (args.length == 1) {
            return List.of("reset").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("reset")) {
            return List.of("gamedata", "world").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .toList();
        }

        return List.of();
    }
}

