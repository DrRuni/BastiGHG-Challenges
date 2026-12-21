package runi.myddns.challenges.games.chunkrandomizer.guis;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import runi.myddns.challenges.core.language.LanguageManager;
import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.MobCategories;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.MobCategories.Category;
import runi.myddns.challenges.games.chunkrandomizer.managers.GameSettingsManager.Difficulty;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class MobExclusionGUI implements Listener {

    private static final int SIZE = 54;

    private static final int CATEGORY_SLOT = 4;

    private static final int FIRST_MOB_SLOT = 9;
    private static final int LAST_MOB_SLOT = 44;

    private static final int PREVIOUS_SLOT = 45;
    private static final int BACK_SLOT = 49;
    private static final int NEXT_SLOT = 53;

    private static final int[] BOSS_SLOTS_1 = {31};
    private static final int[] BOSS_SLOTS_2 = {29, 33};
    private static final int[] BOSS_SLOTS_3 = {29, 31, 33};
    private static final int[] BOSS_SLOTS_4 = {28, 30, 32, 34};


    private static final Category[] PAGES = {
            Category.PASSIVE,
            Category.MEDIUM,
            Category.DANGEROUS,
            Category.BOSS
    };

    private final ChunkRandomizerGame game;
    private final LanguageManager language;

    public MobExclusionGUI(ChunkRandomizerGame game) {
        this.game = game;
        this.language = game.getLanguageManager();
    }

    // ============================================================
    // GUI ÖFFNEN
    // ============================================================

    public void open(Player player) {

        if (!game.isLoaded()) return;
        if (game.getDataManager().getData() == null) return;

        Difficulty difficulty =
                game.getGameSettingsManager().getDifficulty();

        MenuHolder holder = new MenuHolder(difficulty);

        buildInventory(holder);

        player.openInventory(holder.getInventory());
    }

    // ============================================================
    // GUI AUFBAUEN
    // ============================================================

    private void buildInventory(MenuHolder holder) {

        Inventory inventory = holder.getInventory();

        inventory.clear();
        holder.mobSlots.clear();

        Category category = PAGES[holder.page];

        fillFrame(inventory, holder.difficulty);

        // Kategorieanzeige
        inventory.setItem(
                CATEGORY_SLOT,
                createCategoryItem(holder, category)
        );

        // Alle Mobs der aktuellen Kategorie
        List<EntityType> mobs = getPageMobs(
                holder.difficulty,
                category
        );

        if (category == Category.BOSS && mobs.size() <= 4) {

            placeBossMobs(holder, mobs);

        } else {

            int slot = FIRST_MOB_SLOT;

            for (EntityType type : mobs) {

                if (slot > LAST_MOB_SLOT) break;

                placeMob(holder, slot, type);

                slot++;
            }
        }

        // Vorherige Seite
        if (holder.page > 0) {

            inventory.setItem(
                    PREVIOUS_SLOT,
                    createPageButton(
                            language.get("gui.mob-exclusion.previous"),
                            PAGES[holder.page - 1]
                    )
            );
        }

        // Nächste Seite
        if (holder.page < PAGES.length - 1) {

            inventory.setItem(
                    NEXT_SLOT,
                    createPageButton(
                            language.get("gui.mob-exclusion.next"),
                            PAGES[holder.page + 1]
                    )
            );
        }

        // Zurück
        inventory.setItem(
                BACK_SLOT,
                GUIUtils.createBackButton()
        );
    }

    // ============================================================
// MOB-PLATZIERUNG
// ============================================================

    private void placeMob(
            MenuHolder holder,
            int slot,
            EntityType type
    ) {

        holder.getInventory().setItem(
                slot,
                createMobItem(holder.difficulty, type)
        );

        holder.mobSlots.put(slot, type);
    }

    private void placeBossMobs(
            MenuHolder holder,
            List<EntityType> mobs
    ) {

        int[] slots = switch (mobs.size()) {

            case 1 -> BOSS_SLOTS_1;
            case 2 -> BOSS_SLOTS_2;
            case 3 -> BOSS_SLOTS_3;
            case 4 -> BOSS_SLOTS_4;

            default -> new int[0];
        };

        for (int i = 0; i < slots.length; i++) {

            placeMob(
                    holder,
                    slots[i],
                    mobs.get(i)
            );
        }
    }

    // ============================================================
    // MOBS DER AKTUELLEN SEITE
    // ============================================================

    private List<EntityType> getPageMobs(
            Difficulty difficulty,
            Category category
    ) {

        List<EntityType> fixedExclusions =
                game.getDifficultyManager()
                        .getFixedExclusions(difficulty);

        return MobCategories.getMobs(category)
                .stream()
                .filter(type -> !fixedExclusions.contains(type))
                .toList();
    }

    // ============================================================
    // KATEGORIEANZEIGE
    // ============================================================

    private ItemStack createCategoryItem(
            MenuHolder holder,
            Category category
    ) {

        List<EntityType> mobs = getPageMobs(
                holder.difficulty,
                category
        );

        long allowed = mobs.stream()
                .filter(type ->
                        game.getDifficultyManager()
                                .isMobAllowed(holder.difficulty, type)
                )
                .count();

        return GUIUtils.createItem(
                getCategoryMaterial(category),
                getCategoryName(category),
                TextColor.color(getCategoryColor(category)),

                Component.empty(),

                Component.text(
                        language.get("gui.mob-exclusion.page", "current", holder.page + 1)
                                .replace("%total%", String.valueOf(PAGES.length)),
                        TextColor.color(GUI_DESCRIPTION)
                ),

                Component.empty(),

                Component.text(
                        language.get("gui.mob-exclusion.allowed-count", "count", allowed),
                        TextColor.color(GUI_ENABLED)
                ),

                Component.text(
                        language.get("gui.mob-exclusion.excluded-count", "count", mobs.size() - allowed),
                        TextColor.color(GUI_DISABLED)
                )
        );
    }

    // ============================================================
    // MOB-ITEM ERSTELLEN
    // ============================================================

    private ItemStack createMobItem(
            Difficulty difficulty,
            EntityType type
    ) {

        Material material = getMobMaterial(type);

        boolean enabled =
                game.getDifficultyManager()
                        .isMobAllowed(difficulty, type);

        ItemStack item = GUIUtils.createItem(
                material,
                type.name().replace("_", " "),
                TextColor.color(
                        enabled ? GUI_ENABLED : GUI_INACTIVE
                ),
                enabled,

                Component.empty(),

                Component.text(language.get("gui.common.status"))
                        .color(TextColor.color(GUI_DESCRIPTION))
                        .append(Component.text(
                                enabled
                                        ? language.get("gui.mob-exclusion.enabled")
                                        : language.get("gui.mob-exclusion.disabled"),
                                TextColor.color(
                                        enabled
                                                ? GUI_ENABLED
                                                : GUI_DISABLED
                                )
                        )),

                Component.empty(),

                Component.text(
                        enabled
                                ? language.get("gui.mob-exclusion.click-exclude")
                                : language.get("gui.mob-exclusion.click-allow"),
                        TextColor.color(GUI_CLICK_HINT)
                )
        );

        item.editMeta(meta -> {

            Component name = meta.displayName();

            if (name != null) {

                meta.displayName(
                        Component.translatable(type.translationKey())
                                .style(name.style())
                                .decoration(
                                        TextDecoration.STRIKETHROUGH,
                                        !enabled
                                )
                );
            }

            meta.setEnchantmentGlintOverride(enabled);
        });

        return item;
    }

    private Material getMobMaterial(EntityType type) {

        Material material = Material.matchMaterial(
                type.name() + "_SPAWN_EGG"
        );

        if (material != null && material.isItem()) {
            return material;
        }

        // Ersatzicons für Mobs ohne eigenes Spawn-Ei
        return switch (type) {

            case GIANT -> Material.ZOMBIE_HEAD;

            case ILLUSIONER -> Material.BOW;

            default -> Material.EGG;
        };
    }

    // ============================================================
    // SEITENNAVIGATION
    // ============================================================

    private ItemStack createPageButton(
            String name,
            Category category
    ) {

        return GUIUtils.createItem(
                Material.ARROW,
                name,
                TextColor.color(GUI_NAVIGATION),

                Component.empty(),

                Component.text(
                        getCategoryName(category),
                        TextColor.color(getCategoryColor(category))
                )
        );
    }

    // ============================================================
    // KATEGORIEEINSTELLUNGEN
    // ============================================================

    private String getCategoryName(Category category) {

        return switch (category) {

            case PASSIVE -> language.get("gui.mob-exclusion.categories.passive");

            case MEDIUM -> language.get("gui.mob-exclusion.categories.medium");

            case DANGEROUS -> language.get("gui.mob-exclusion.categories.dangerous");

            case BOSS -> language.get("gui.mob-exclusion.categories.boss");
        };
    }

    private int getCategoryColor(Category category) {

        return switch (category) {

            case PASSIVE -> GUI_ENABLED;

            case MEDIUM -> YELLOW;

            case DANGEROUS -> GUI_RESET;

            case BOSS -> PURPLE;
        };
    }

    private Material getCategoryMaterial(Category category) {

        return switch (category) {

            case PASSIVE -> Material.WHEAT;

            case MEDIUM -> Material.IRON_SWORD;

            case DANGEROUS -> Material.DIAMOND_SWORD;

            case BOSS -> Material.NETHER_STAR;
        };
    }

    // ============================================================
    // RAHMEN
    // ============================================================

    private void fillFrame(
            Inventory inventory,
            Difficulty difficulty
    ) {

        Material material = getFrameMaterial(difficulty);

        ItemStack pane = new ItemStack(material);

        pane.editMeta(meta ->
                meta.displayName(Component.text(" "))
        );

        // Nur obere und untere Reihe ausfüllen
        for (int slot = 0; slot < 9; slot++) {
            inventory.setItem(slot, pane.clone());
        }

        for (int slot = SIZE - 9; slot < SIZE; slot++) {
            inventory.setItem(slot, pane.clone());
        }
    }

    private Material getFrameMaterial(Difficulty difficulty) {

        return switch (difficulty) {

            case EASY -> Material.LIME_STAINED_GLASS_PANE;

            case NORMAL -> Material.YELLOW_STAINED_GLASS_PANE;

            case HARD -> Material.RED_STAINED_GLASS_PANE;
        };
    }

    // ============================================================
    // MOB-AUSSCHLUSS ABSICHERN
    // ============================================================

    private boolean canExcludeMob(
            Difficulty difficulty,
            EntityType type
    ) {

        return Arrays.stream(Category.values())
                .flatMap(category ->
                        game.getDifficultyManager()
                                .getAllowedMobs(difficulty, category)
                                .stream()
                )
                .anyMatch(mob -> mob != type);
    }

    // ============================================================
    // INVENTAR-INTERAKTION
    // ============================================================

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        Inventory inventory =
                event.getView().getTopInventory();

        if (!(inventory.getHolder() instanceof MenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getClickedInventory() != inventory) return;
        if (!game.isLoaded()) return;

        int slot = event.getRawSlot();

        // Vorherige Seite
        if (slot == PREVIOUS_SLOT && holder.page > 0) {

            holder.page--;

            Sounds.playClick(player);

            buildInventory(holder);

            return;
        }

        // Nächste Seite
        if (slot == NEXT_SLOT && holder.page < PAGES.length - 1) {

            holder.page++;

            Sounds.playClick(player);

            buildInventory(holder);

            return;
        }

        // Zurück
        if (slot == BACK_SLOT) {

            Sounds.playBack(player);

            Bukkit.getScheduler().runTask(
                    game.getPlugin(),
                    () -> {

                        if (player.isOnline()
                                && game.isLoaded()
                                && player.getOpenInventory()
                                .getTopInventory() == inventory) {

                            game.getDifficultySettingsGUI()
                                    .open(player);
                        }
                    }
            );

            return;
        }

        // Mob auswählen
        EntityType type = holder.mobSlots.get(slot);

        if (type == null) return;

        boolean enabled =
                game.getDifficultyManager()
                        .isMobAllowed(holder.difficulty, type);

        // Mindestens ein Mob muss erlaubt bleiben
        if (enabled && !canExcludeMob(holder.difficulty, type)) {

            Sounds.playDanger(player);

            player.sendMessage(
                    Component.text(
                            language.get("gui.mob-exclusion.minimum"),
                            TextColor.color(GUI_RESET)
                    )
            );

            return;
        }

        game.getGameSettingsManager()
                .toggleExcludedMob(holder.difficulty, type);

        Sounds.playClick(player);

        refreshOpenInventories();
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {

        if (event.getView().getTopInventory()
                .getHolder() instanceof MenuHolder) {

            event.setCancelled(true);
        }
    }

    // ============================================================
    // GEÖFFNETE MENÜS AKTUALISIEREN
    // ============================================================

    public void refreshOpenInventories() {

        for (Player player : Bukkit.getOnlinePlayers()) {

            Inventory top = player.getOpenInventory()
                    .getTopInventory();

            if (top.getHolder() instanceof MenuHolder holder) {

                buildInventory(holder);
            }
        }
    }

    // ============================================================
    // INVENTORY HOLDER
    // ============================================================

    private class MenuHolder implements InventoryHolder {

        private final Inventory inventory;
        private final Difficulty difficulty;

        private int page = 0;

        private final Map<Integer, EntityType> mobSlots =
                new LinkedHashMap<>();

        private MenuHolder(Difficulty difficulty) {

            this.difficulty = difficulty;

            String difficultyName = switch (difficulty) {
                case EASY -> language.get("gui.difficulty.easy.name");
                case NORMAL -> language.get("gui.difficulty.normal.name");
                case HARD -> language.get("gui.difficulty.hard.name");
            };

            this.inventory = Bukkit.createInventory(
                    this,
                    SIZE,
                    GUIUtils.createTitle(
                            "ChunkRandomizer",
                            language.get("gui.mob-exclusion.title", "difficulty", difficultyName),
                            ORANGE,
                            BLOOD_ORANGE
                    )
            );
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}