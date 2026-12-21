package runi.myddns.challenges.core.utils;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.boss.BarColor;

@SuppressWarnings("unused")
public class DisplayColor {

    // ============================================================
// 🎨 GUI DESIGN STANDARD
// ============================================================

    public static final int GUI_BUTTON      = 0x65C9BE;
    public static final int GUI_START       = 0x9BE870;
    public static final int GUI_RESET       = 0xE53935;
    public static final int GUI_NAVIGATION  = 0x00AAAA;
    public static final int GUI_DESCRIPTION = 0xAAAAAA;
    public static final int GUI_ENABLED     = 0x9BE870;
    public static final int GUI_DISABLED    = 0xC47A6B;
    public static final int GUI_INACTIVE    = 0x888888;
    public static final int GUI_CLICK_HINT  = 0x9FE2BF;

    // ============================================================
    // ⚪ GRAU / NEUTRAL
    // ============================================================

    public static final int WHITE = 0xFFFFFF;
    public static final int SOFT_WHITE = 0xF5F5F5;
    public static final int SILVER = 0xC0C0C0;
    public static final int LIGHT_GREY = 0xAAAAAA;
    public static final int GREY = 0x888888;
    public static final int DARK_GREY = 0x555555;
    public static final int CHARCOAL = 0x36454F;
    public static final int GRAPHITE = 0x414A4C;
    public static final int BLACK = 0x000000;

    // ============================================================
    // 🔴 ROT
    // ============================================================

    public static final int RED = 0xFF5555;
    public static final int BRIGHT_RED = 0xFF2020;
    public static final int NEON_RED = 0xFF0033;
    public static final int DARK_RED = 0xA61B1B;
    public static final int BLOOD_RED = 0x8A0303;
    public static final int CRIMSON = 0xDC143C;
    public static final int SCARLET = 0xFF2400;
    public static final int WINE_RED = 0x722F37;
    public static final int LOAD_RED = 0xC47A6B;

    // ============================================================
    // 🟠 ORANGE / KUPFER
    // ============================================================

    public static final int ORANGE = 0xFFAA00;
    public static final int BRIGHT_ORANGE = 0xFF7A00;
    public static final int BLOOD_ORANGE = 0xFF4500;
    public static final int DARK_ORANGE = 0xCC5500;
    public static final int COPPER = 0xD9825B;
    public static final int REAL_COPPER = 0xB87333;
    public static final int BRONZE = 0xCD7F32;
    public static final int AMBER = 0xFFBF00;
    public static final int FIRE = 0xFF5A1F;

    // ============================================================
    // 🟡 GELB / GOLD
    // ============================================================

    public static final int YELLOW = 0xFFD54F;
    public static final int BRIGHT_YELLOW = 0xFFFF33;
    public static final int GOLD = 0xFFD700;
    public static final int DARK_GOLD = 0xB8860B;
    public static final int HONEY = 0xFFC30B;
    public static final int LEMON = 0xFFF44F;

    // ============================================================
    // 🟢 GRÜN
    // ============================================================

    public static final int GREEN = 0x55CC44;
    public static final int SOFT_LIME = 0x9BE870;
    public static final int BRIGHT_GREEN = 0x33FF66;
    public static final int DEEP_GREEN = 0x1F5E2A;
    public static final int NEON_GREEN = 0x39FF14;
    public static final int DARK_GREEN = 0x2E7D32;
    public static final int FOREST_GREEN = 0x228B22;
    public static final int LIME = 0xB8FF32;
    public static final int CHARTREUSE = 0xADFF2F;
    public static final int MINT = 0x98FF98;
    public static final int EMERALD = 0x50C878;
    public static final int OLIVE = 0x808000;

    // ============================================================
    // 🔵 BLAU
    // ============================================================

    public static final int BLUE = 0x3366FF;
    public static final int BRIGHT_BLUE = 0x0096FF;
    public static final int LIGHT_BLUE = 0x7FD8FF;
    public static final int SKY_BLUE = 0x87CEEB;
    public static final int ELECTRIC_BLUE = 0x2C75FF;
    public static final int DEEP_BLUE = 0x003399;
    public static final int NAVY = 0x000080;
    public static final int MIDNIGHT_BLUE = 0x191970;

    // ============================================================
    // 🩵 TÜRKIS / CYAN
    // ============================================================

    public static final int CYAN = 0x20D5C2;
    public static final int BRIGHT_CYAN = 0x00FFFF;
    public static final int TURQUOISE = 0x40E0D0;
    public static final int AQUA = 0x00E5FF;
    public static final int TEAL = 0x008080;
    public static final int PETROL = 0x007A78;
    public static final int SEAFOAM = 0x9FE2BF;
    public static final int ICE_BLUE = 0xB2FFFF;

    // ============================================================
    // 🟣 VIOLETT / LILA
    // ============================================================

    public static final int PURPLE = 0xAA55FF;
    public static final int VIOLET = 0x8F00FF;
    public static final int DARK_PURPLE = 0x4B0082;
    public static final int INDIGO = 0x4B0082;
    public static final int NEON_PURPLE = 0xBE00FF;
    public static final int LAVENDER = 0xB57EDC;
    public static final int AMETHYST = 0x9966CC;

    // ============================================================
    // 💗 PINK / MAGENTA
    // ============================================================

    public static final int PINK = 0xFF4FD8;
    public static final int HOT_PINK = 0xFF69B4;
    public static final int NEON_PINK = 0xFF1493;
    public static final int MAGENTA = 0xFF00FF;
    public static final int ROSE = 0xFF5C8A;
    public static final int FUCHSIA = 0xFF00AA;

    // ============================================================
    // 🌿 NATUR / ERDE
    // ============================================================

    public static final int BROWN = 0x8B5A2B;
    public static final int DARK_BROWN = 0x5C4033;
    public static final int SAND = 0xC2B280;
    public static final int BEIGE = 0xF5F5DC;
    public static final int MOSS = 0x8A9A5B;
    public static final int SAGE = 0x9CAF88;

    // ============================================================
    // 💎 SPEZIAL / NEON
    // ============================================================

    public static final int NEON_CYAN = 0x00FFFF;
    public static final int NEON_YELLOW = 0xFFFF00;
    public static final int ELECTRIC_PURPLE = 0xBF00FF;
    public static final int CYBER_GREEN = 0x00FF99;
    public static final int LASER_BLUE = 0x00BFFF;

    // ============================================================
    // GAME TIMER COLORS
    // ============================================================

    // ChunkRandomizer
    public static final TextColor[] CR_TIMER_COLORS = {
            TextColor.color(GOLD),
            TextColor.color(ORANGE),
            TextColor.color(BLOOD_ORANGE)
    };

    // LevelBlock
    public static final TextColor[] LBLOCK_TIMER_COLORS = {
            TextColor.color(LIME),
            TextColor.color(DARK_GREEN)
    };

    // LevelBorder
    public static final TextColor[] LBORDER_TIMER_COLORS = {
            TextColor.color(LIGHT_BLUE),
            TextColor.color(MIDNIGHT_BLUE)
    };

    // MobArmyBattle
    public static final BarColor MAB_TIMER_COLOR = BarColor.BLUE;

    private DisplayColor() {}
}