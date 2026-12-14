package runi.myddns.challenges.games.chunkrandomizer.difficulty;

import org.bukkit.entity.EntityType;

import java.util.Arrays;
import java.util.List;

public final class MobCategories {

    public enum Category {
        PASSIVE,
        MEDIUM,
        DANGEROUS,
        BOSS
    }

    // ============================================================
    // SEITE 1 - FRIEDLICHE UND NEUTRALE MOBS
    // ============================================================

    private static final List<EntityType> PASSIVE_MOBS = List.of(

            // Nutztiere
            EntityType.COW,
            EntityType.MOOSHROOM,
            EntityType.SHEEP,
            EntityType.PIG,
            EntityType.CHICKEN,
            EntityType.RABBIT,

            // Reit- und Lasttiere
            EntityType.HORSE,
            EntityType.SKELETON_HORSE,
            EntityType.ZOMBIE_HORSE,
            EntityType.DONKEY,
            EntityType.MULE,
            EntityType.CAMEL,
            EntityType.LLAMA,
            EntityType.TRADER_LLAMA,

            // Katzen und Hunde
            EntityType.CAT,
            EntityType.OCELOT,
            EntityType.WOLF,
            EntityType.FOX,

            // Wildtiere
            EntityType.ARMADILLO,
            EntityType.GOAT,
            EntityType.PANDA,
            EntityType.POLAR_BEAR,
            EntityType.SNIFFER,

            // Amphibische Tiere
            EntityType.FROG,
            EntityType.TURTLE,

            // Fliegende Mobs
            EntityType.BAT,
            EntityType.PARROT,
            EntityType.BEE,
            EntityType.ALLAY,
            EntityType.HAPPY_GHAST,

            // Dorfbewohner und Händler
            EntityType.VILLAGER,
            EntityType.WANDERING_TRADER,

            // Golems
            EntityType.COPPER_GOLEM,
            EntityType.SNOW_GOLEM,

            // Sonstige Mobs
            EntityType.STRIDER,
            EntityType.SULFUR_CUBE
    );

    // ============================================================
    // SEITE 2 - LEICHTE GEGNER
    // ============================================================

    private static final List<EntityType> MEDIUM_MOBS = List.of(

            // Zombie-Familie
            EntityType.ZOMBIE,
            EntityType.ZOMBIE_VILLAGER,
            EntityType.HUSK,
            EntityType.DROWNED,
            EntityType.CAMEL_HUSK,
            EntityType.ZOMBIE_NAUTILUS,

            // Piglin-Familie
            EntityType.PIGLIN,
            EntityType.ZOMBIFIED_PIGLIN,

            // Skelett-Familie
            EntityType.SKELETON,
            EntityType.STRAY,
            EntityType.BOGGED,
            EntityType.PARCHED,

            // Spinnen
            EntityType.SPIDER,
            EntityType.CAVE_SPIDER,

            // Schleim-Familie
            EntityType.SLIME,
            EntityType.MAGMA_CUBE,

            // Kleine Gegner
            EntityType.SILVERFISH,
            EntityType.ENDERMITE,

            // Sonstige Gegner
            EntityType.CREEPER,
            EntityType.PILLAGER,

            // Fliegende Gegner
            EntityType.PHANTOM
    );

    // ============================================================
    // SEITE 3 - GEFÄHRLICHE GEGNER
    // ============================================================

    private static final List<EntityType> DANGEROUS_MOBS = List.of(

            // Fliegende Gegner
            EntityType.GHAST,
            EntityType.BLAZE,
            EntityType.VEX,

            // Elementare Gegner
            EntityType.BREEZE,

            // Magische Gegner
            EntityType.WITCH,
            EntityType.EVOKER,
            EntityType.ILLUSIONER,

            // Illager und Begleiter
            EntityType.VINDICATOR,
            EntityType.RAVAGER,

            // Nether-Gegner
            EntityType.PIGLIN_BRUTE,
            EntityType.HOGLIN,
            EntityType.ZOGLIN,
            EntityType.WITHER_SKELETON,

            // End-Gegner
            EntityType.ENDERMAN,
            EntityType.SHULKER,

            // Große und starke Gegner
            EntityType.GIANT,
            EntityType.IRON_GOLEM,
            EntityType.CREAKING,

            // Wassergegner
            EntityType.GUARDIAN
    );

    // ============================================================
    // SEITE 4 - BOSS-MOBS
    // ============================================================

    private static final List<EntityType> BOSS_MOBS = List.of(
            EntityType.ENDER_DRAGON,
            EntityType.WITHER,
            EntityType.WARDEN,
            EntityType.ELDER_GUARDIAN
    );

    // ============================================================
    // GRUNDSÄTZLICH AUSGESCHLOSSENE WASSERTIERE
    // ============================================================

    private static final List<EntityType> EXCLUDED_WATER_MOBS = List.of(
            EntityType.AXOLOTL,
            EntityType.COD,
            EntityType.DOLPHIN,
            EntityType.GLOW_SQUID,
            EntityType.NAUTILUS,
            EntityType.PUFFERFISH,
            EntityType.SALMON,
            EntityType.SQUID,
            EntityType.TADPOLE,
            EntityType.TROPICAL_FISH
    );

    // ============================================================
    // BESONDERE MOB-GRUPPEN
    // ============================================================

    private static final List<EntityType> FLYING_MOBS = List.of(
            EntityType.ALLAY,
            EntityType.BAT,
            EntityType.BEE,
            EntityType.PARROT,
            EntityType.PHANTOM,
            EntityType.GHAST,
            EntityType.HAPPY_GHAST,
            EntityType.BLAZE,
            EntityType.VEX,
            EntityType.WITHER,
            EntityType.ENDER_DRAGON
    );

    private static final List<EntityType> SIMPLE_MOBS = List.of(
            EntityType.COW,
            EntityType.SHEEP,
            EntityType.PIG,
            EntityType.CHICKEN,
            EntityType.RABBIT
    );

    private MobCategories() {
    }

    // ============================================================
    // MOB-VALIDIERUNG
    // ============================================================

    public static boolean isValidMob(EntityType type) {

        return type != null
                && type.isAlive()
                && type.isSpawnable()
                && !EXCLUDED_WATER_MOBS.contains(type)
                && getCategory(type) != null;
    }

    // ============================================================
    // MOB-KATEGORIEN
    // ============================================================

    public static Category getCategory(EntityType type) {

        if (PASSIVE_MOBS.contains(type)) {
            return Category.PASSIVE;
        }

        if (MEDIUM_MOBS.contains(type)) {
            return Category.MEDIUM;
        }

        if (DANGEROUS_MOBS.contains(type)) {
            return Category.DANGEROUS;
        }

        if (BOSS_MOBS.contains(type)) {
            return Category.BOSS;
        }

        return null;
    }

    public static List<EntityType> getMobs(Category category) {

        List<EntityType> mobs = switch (category) {

            case PASSIVE -> PASSIVE_MOBS;

            case MEDIUM -> MEDIUM_MOBS;

            case DANGEROUS -> DANGEROUS_MOBS;

            case BOSS -> BOSS_MOBS;
        };

        return mobs.stream()
                .filter(MobCategories::isValidMob)
                .toList();
    }

    public static List<EntityType> getAllMobs() {

        return Arrays.stream(Category.values())
                .flatMap(category -> getMobs(category).stream())
                .toList();
    }

    // ============================================================
    // GETTER
    // ============================================================

    public static List<EntityType> getPassiveMobs() {
        return getMobs(Category.PASSIVE);
    }

    public static List<EntityType> getMediumMobs() {
        return getMobs(Category.MEDIUM);
    }

    public static List<EntityType> getDangerousMobs() {
        return getMobs(Category.DANGEROUS);
    }

    public static List<EntityType> getBossMobs() {
        return getMobs(Category.BOSS);
    }

    public static List<EntityType> getExcludedWaterMobs() {
        return EXCLUDED_WATER_MOBS;
    }

    public static List<EntityType> getWaterMobs() {
        return EXCLUDED_WATER_MOBS;
    }

    public static List<EntityType> getFlyingMobs() {
        return FLYING_MOBS;
    }

    public static List<EntityType> getSimpleMobs() {
        return SIMPLE_MOBS;
    }
}