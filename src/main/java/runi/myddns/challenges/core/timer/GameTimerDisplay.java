package runi.myddns.challenges.core.timer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import runi.myddns.challenges.ChallengeMain;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class GameTimerDisplay {

    public enum DisplayMode {
        ACTIONBAR,
        BOSSBAR
    }

    private final ChallengeMain plugin;
    private final GameTimerManager timerManager;
    private final String gameId;
    private final DisplayMode displayMode;
    private final BooleanSupplier started;
    private final TextColor[] colors;
    private float gradientTick;
    private final BarColor bossBarColor;
    private final BarStyle bossBarStyle;
    private final Supplier<String> bossBarTitle;

    private BossBar bossBar;
    private String customMessage;

    private BukkitTask task;

    public GameTimerDisplay(
            ChallengeMain plugin,
            GameTimerManager timerManager,
            String gameId,
            BooleanSupplier started,
            TextColor... colors
    ) {

        if (colors.length < 2) {
            throw new IllegalArgumentException(
                    "At least two colors are required."
            );
        }

        this.plugin = plugin;
        this.timerManager = timerManager;
        this.gameId = gameId;

        this.displayMode = DisplayMode.ACTIONBAR;

        this.started = started;
        this.colors = colors.clone();

        this.bossBarColor = null;
        this.bossBarStyle = null;
        this.bossBarTitle = null;
    }

    public GameTimerDisplay(
            ChallengeMain plugin,
            GameTimerManager timerManager,
            String gameId,
            BarColor bossBarColor,
            BarStyle bossBarStyle,
            Supplier<String> bossBarTitle
    ) {

        if (bossBarColor == null || bossBarStyle == null
                || bossBarTitle == null) {
            throw new IllegalArgumentException(
                    "Bossbar settings cannot be null."
            );
        }

        this.plugin = plugin;
        this.timerManager = timerManager;
        this.gameId = gameId;

        this.displayMode = DisplayMode.BOSSBAR;

        this.started = null;
        this.colors = new TextColor[0];

        this.bossBarColor = bossBarColor;
        this.bossBarStyle = bossBarStyle;
        this.bossBarTitle = bossBarTitle;
    }

    public void start() {

        if (task != null) return;

        switch (displayMode) {

            case ACTIONBAR -> task =
                    Bukkit.getScheduler().runTaskTimer(
                            plugin,
                            this::updateActionBar,
                            0L,
                            2L
                    );

            case BOSSBAR -> {

                ensureBossBarExists();

                task = Bukkit.getScheduler().runTaskTimer(
                        plugin,
                        () -> updateBossBar(),
                        0L,
                        20L
                );
            }
        }
    }

    private void updateActionBar() {

        boolean active = started.getAsBoolean();

        Component display = active
                ? animatedGradient(timerManager.getFormattedTime())
                : Component.empty();

        if (active) {
            gradientTick = (gradientTick + 0.08f) % colors.length;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (!plugin.getGameWorldManager()
                    .isGamePlayer(player, gameId)) {
                continue;
            }

            player.sendActionBar(display);
        }
    }

    public void ensureBossBarExists() {

        if (displayMode != DisplayMode.BOSSBAR) return;
        if (bossBar != null) return;

        bossBar = Bukkit.createBossBar(
                bossBarTitle.get(),
                bossBarColor,
                bossBarStyle
        );

        bossBar.setProgress(timerManager.getProgress());
        bossBar.setVisible(true);
    }

    public void updateBossBar() {

        if (displayMode != DisplayMode.BOSSBAR) return;
        if (bossBar == null) return;

        String title = customMessage != null
                ? customMessage
                : bossBarTitle.get();

        bossBar.setTitle(title);

        bossBar.setProgress(
                timerManager.getProgress()
        );
    }

    public void updateBossBar(String customMessage) {

        if (displayMode != DisplayMode.BOSSBAR) return;

        this.customMessage = customMessage;

        updateBossBar();
    }

    public void addPlayerToBossBar(Player player) {

        if (displayMode != DisplayMode.BOSSBAR) return;
        if (player == null || !player.isOnline()) return;

        if (!plugin.getGameWorldManager()
                .isGamePlayer(player, gameId)) {
            return;
        }

        ensureBossBarExists();

        if (!bossBar.getPlayers().contains(player)) {
            bossBar.addPlayer(player);
        }

        updateBossBar();
    }

    public void removeBossBarFor(Player player) {

        if (bossBar == null || player == null) return;

        bossBar.removePlayer(player);
    }

    public void removeBossBar() {

        if (bossBar == null) return;

        bossBar.removeAll();
        bossBar.setVisible(false);

        bossBar = null;
        customMessage = null;
    }

    // ============================================================
    // FARBVERLAUF
    // ============================================================

    private Component animatedGradient(String text) {

        TextComponent.Builder builder = Component.text();

        for (int i = 0; i < text.length(); i++) {

            float position = (i * 0.12f + gradientTick) % colors.length;

            int first = (int) position;
            int second = (first + 1) % colors.length;

            float factor = position - first;

            int rgb1 = colors[first].value();
            int rgb2 = colors[second].value();

            int red = interpolate(
                    (rgb1 >> 16) & 0xFF,
                    (rgb2 >> 16) & 0xFF,
                    factor
            );

            int green = interpolate(
                    (rgb1 >> 8) & 0xFF,
                    (rgb2 >> 8) & 0xFF,
                    factor
            );

            int blue = interpolate(
                    rgb1 & 0xFF,
                    rgb2 & 0xFF,
                    factor
            );

            int rgb = (red << 16) | (green << 8) | blue;

            builder.append(
                    Component.text(
                            String.valueOf(text.charAt(i)),
                            TextColor.color(rgb)
                    )
            );
        }

        return builder.build();
    }

    private int interpolate(int first, int second, float factor) {
        return Math.round(first + (second - first) * factor);
    }

    public void stop() {

        if (task != null) {
            task.cancel();
            task = null;
        }

        switch (displayMode) {

            case ACTIONBAR -> clearAll();

            case BOSSBAR -> removeBossBar();
        }

        gradientTick = 0f;
        customMessage = null;
    }

    public void clear(Player player) {

        if (player == null) return;

        switch (displayMode) {

            case ACTIONBAR ->
                    player.sendActionBar(Component.empty());

            case BOSSBAR ->
                    removeBossBarFor(player);
        }
    }

    public void clearAll() {

        if (displayMode == DisplayMode.BOSSBAR) {

            if (bossBar != null) {
                bossBar.removeAll();
            }

            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (!plugin.getGameWorldManager()
                    .isGamePlayer(player, gameId)) {
                continue;
            }

            clear(player);
        }
    }

    public DisplayMode getDisplayMode() {
        return displayMode;
    }

    public boolean isRunning() {
        return task != null;
    }
}


