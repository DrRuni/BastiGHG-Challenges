package runi.myddns.challenges.core.utils;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.boss.BarColor;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public enum GameColor {

    // ============================================================
    // CHUNK RANDOMIZER
    // ============================================================

    CHUNK_RANDOMIZER(
            GOLD,
            ORANGE,
            BLOOD_ORANGE
    ),

    // ============================================================
    // LEVEL BLOCK
    // ============================================================

    LEVEL_BLOCK(
            LIME,
            DARK_GREEN
    ),

    // ============================================================
    // LEVEL BORDER
    // ============================================================

    LEVEL_BORDER(
            LIGHT_BLUE,
            MIDNIGHT_BLUE
    ),

    // ============================================================
    // MOB ARMY BATTLE
    // ============================================================

    MOB_ARMY_BATTLE(
            BarColor.BLUE,
            NamedTextColor.RED,
            NamedTextColor.GOLD,
            NamedTextColor.YELLOW
    );

    // ============================================================
    // FIELDS
    // ============================================================

    private final TextColor[] timerColors;
    private final TextColor[] countdownColors;
    private final BarColor bossBarColor;

    // ============================================================
    // CONSTRUCTOR - ACTIONBAR
    // ============================================================

    GameColor(int... colors) {

        if (colors.length < 2) {
            throw new IllegalArgumentException(
                    "At least two timer colors are required."
            );
        }

        this.bossBarColor = null;
        this.timerColors = new TextColor[colors.length];

        for (int i = 0; i < colors.length; i++) {
            this.timerColors[i] = TextColor.color(colors[i]);
        }

        this.countdownColors = timerColors.clone();
    }

    // ============================================================
    // CONSTRUCTOR - BOSSBAR
    // ============================================================

    GameColor(
            BarColor bossBarColor,
            TextColor... countdownColors
    ) {

        if (bossBarColor == null) {
            throw new IllegalArgumentException(
                    "Bossbar color cannot be null."
            );
        }

        if (countdownColors.length == 0) {
            throw new IllegalArgumentException(
                    "At least one countdown color is required."
            );
        }

        this.bossBarColor = bossBarColor;
        this.timerColors = new TextColor[0];
        this.countdownColors = countdownColors.clone();
    }

    // ============================================================
    // TIMER
    // ============================================================

    public TextColor[] getTimerColors() {

        if (!hasTimerColors()) {
            throw new IllegalStateException(
                    name() + " has no timer gradient."
            );
        }

        return timerColors.clone();
    }

    public boolean hasTimerColors() {
        return timerColors.length >= 2;
    }

    // ============================================================
    // COUNTDOWN
    // ============================================================

    public TextColor[] getCountdownColors() {
        return countdownColors.clone();
    }

    public TextColor getCountdownColor(
            int remainingSeconds,
            int totalSeconds
    ) {

        if (totalSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Countdown duration must be greater than zero."
            );
        }

        int remaining = Math.clamp(
                remainingSeconds,
                1,
                totalSeconds
        );

        int elapsed = totalSeconds - remaining;

        double progress =
                (elapsed + 0.5) / totalSeconds;

        int index = Math.min(
                countdownColors.length - 1,
                (int) (progress * countdownColors.length)
        );

        return countdownColors[index];
    }

    // ============================================================
    // BOSSBAR
    // ============================================================

    public BarColor getBossBarColor() {
        return bossBarColor;
    }

    public boolean hasBossBarColor() {
        return bossBarColor != null;
    }
}