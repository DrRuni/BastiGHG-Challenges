package runi.myddns.challenges.core.utils;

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
            BarColor.BLUE
    );

    // ============================================================
    // FIELDS
    // ============================================================

    private final TextColor[] timerColors;
    private final BarColor bossBarColor;

    // ============================================================
    // CONSTRUCTORS
    // ============================================================

    GameColor(int... colors) {
        this(null, colors);
    }

    GameColor(BarColor bossBarColor, int... colors) {

        this.bossBarColor = bossBarColor;
        this.timerColors = new TextColor[colors.length];

        for (int i = 0; i < colors.length; i++) {
            this.timerColors[i] = TextColor.color(colors[i]);
        }
    }

    // ============================================================
    // TIMER
    // ============================================================

    public TextColor[] getTimerColors() {

        if (timerColors.length < 2) {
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
        return getTimerColors();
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
