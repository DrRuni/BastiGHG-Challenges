package runi.myddns.challenges.games.levelborder.managers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import runi.myddns.challenges.games.levelborder.LevelBorderGame;
import runi.myddns.challenges.core.utils.ColorUtil;

public class TimerManager {

    private final LevelBorderGame game;
    private final BorderDataManager data;

    private BukkitRunnable task;
    private long seconds;
    private float gradientTick = 0f;

    public TimerManager(LevelBorderGame game, BorderDataManager data) {
        this.game = game;
        this.data = data;

        this.seconds = data.getTimerSeconds();
        start();
    }

    private void start() {
        if (task != null) return;

        task = new BukkitRunnable() {

            int saveCounter = 0;
            int tickCounter = 0;

            @Override
            public void run() {

                boolean hasPlayers = Bukkit.getOnlinePlayers().stream()
                        .anyMatch(game::isLevelBorderPlayer);

                if (!hasPlayers) return;

                if (!data.isActive()) {
                    clearActionBar();
                    return;
                }

                tickCounter++;

                if (tickCounter % 20 == 0) {
                    seconds++;
                    saveCounter++;

                    if (saveCounter >= 10) {
                        save();
                        saveCounter = 0;
                    }
                }

                String animated = ColorUtil.animatedBlueGradient(
                        formatTime(seconds),
                        gradientTick
                );

                gradientTick += 0.35f;

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!game.isLevelBorderPlayer(player)) continue;
                    player.sendActionBar(
                            LegacyComponentSerializer.legacySection().deserialize(animated)
                    );
                }
            }
        };

        task.runTaskTimer(game.getPlugin(), 0L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }

        save();
        clearActionBar();
    }

    private void clearActionBar() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!game.isLevelBorderPlayer(player)) continue;
            player.sendActionBar(Component.text(" "));
        }
    }

    private void save() {
        data.setTimer(seconds);
    }

    public void reset() {
        seconds = 0;
        save();
        clearActionBar();
    }

    public long getSeconds() {
        return seconds;
    }

    private String formatTime(long totalSeconds) {
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long secs = totalSeconds % 60;

        if (days > 0) return String.format("%dd %dh %dm", days, hours, minutes);
        if (hours > 0) return String.format("%dh %dm %ds", hours, minutes, secs);
        if (minutes > 0) return String.format("%dm %ds", minutes, secs);

        return secs + "s";
    }
}