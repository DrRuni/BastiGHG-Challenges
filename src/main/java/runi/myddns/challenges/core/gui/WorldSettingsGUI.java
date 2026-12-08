package runi.myddns.challenges.core.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.core.world.GameWorldSettingsManager;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;

import static runi.myddns.challenges.core.utils.ColorUtil.gradientText;
import static runi.myddns.challenges.core.utils.DisplayColor.*;

import java.util.Locale;

public class WorldSettingsGUI implements Listener {

    private static final int SIZE = 45;

    private static final int DIFFICULTY_SLOT = 10;
    private static final int MOB_SPAWNING_SLOT = 13;
    private static final int KEEP_INVENTORY_SLOT = 16;
    private static final int NIGHT_VISION_SLOT = 20;
    private static final int WORLD_TIME_SLOT = 22;
    private static final int DAYLIGHT_CYCLE_SLOT = 24;

    // MobArmyBattle Settings
    private static final int BLOCK_RANDOMIZER_SLOT = 28;
    private static final int CHEST_RANDOMIZER_SLOT = 30;
    private static final int MOB_EXCLUSIONS_SLOT = 32;
    private static final int RANDOMIZER_RESET_SLOT = 34;

    // Navigation
    private static final int BACK_SLOT = 40;

    private static class WorldSettingsHolder
            implements InventoryHolder {

        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @org.jetbrains.annotations.NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final ResetManagementGUI resetManagementGUI;
    private final ChallengeMain plugin;

    private Component getGameTitle(ChallengeGame game) {

        String gameName = game.getDisplayName();

        return switch (game.getId().toLowerCase(Locale.ROOT)) {
            case "mobarmybattle" -> gradientText(gameName,
                    BRIGHT_RED,
                    BLUE);

            case "levelborder" -> gradientText(gameName,
                    LIGHT_BLUE,
                    DEEP_BLUE);

            case "levelblock" -> gradientText(gameName,
                    LIME,
                    DARK_GREEN);

            case "chunkrandomizer" -> gradientText(
                    gameName,
                    ORANGE,
                    BLOOD_ORANGE
            );

            default ->
                    gradientText(
                            gameName,
                            WHITE,
                            LIGHT_GREY
                    );
        };
    }

    public WorldSettingsGUI(ChallengeMain plugin) {
        this.plugin = plugin;

        this.resetManagementGUI =
                new ResetManagementGUI(plugin);
    }

    public void openResetManagement(Player player) {
        resetManagementGUI.open(player);
    }

    public void open(Player player) {

        ChallengeGame game = plugin.getGameManager().getSelectedGame();

        if (game == null || !game.isLoaded()) {
            plugin.getLobbyDisplayManager().setLoadStatus(
                    plugin.getLanguageManager()
                            .get("world-settings.load-first"),
                    0xFFAA00
            );
            return;
        }

        GameWorldSettingsManager settings =
                game.getWorldSettingsManager();

        WorldSettingsHolder holder = new WorldSettingsHolder();

        Inventory inv = Bukkit.createInventory(
                holder,
                SIZE,
                getGameTitle(game)
                        .append(Component.text(
                                " » World",
                                TextColor.color(BLACK)
                        ))
        );

        holder.setInventory(inv);

        GUIUtils.fillFrame(inv, getFrameMaterial(game));

        boolean mobSpawningOn = settings.isMobSpawningEnabled();
        boolean keepInvOn = settings.isKeepInventoryEnabled();
        boolean nightVisionOn = settings.isNightVisionEnabled();
        boolean daylightCycleOn = settings.isDaylightCycleEnabled();
        String difficulty = settings.getDifficulty();
        long currentTime = settings.getWorldTime();

        inv.setItem(DIFFICULTY_SLOT, createDifficultyItem(difficulty));

        inv.setItem(MOB_SPAWNING_SLOT, createToggleItem(
                mobSpawningOn ? Material.ZOMBIE_HEAD : Material.PLAYER_HEAD,
                "world-settings.mob-spawning",
                mobSpawningOn
        ));

        inv.setItem(KEEP_INVENTORY_SLOT, createToggleItem(
                keepInvOn ? Material.LIME_WOOL : Material.RED_WOOL,
                "world-settings.keep-inventory",
                keepInvOn
        ));

        inv.setItem(NIGHT_VISION_SLOT, createToggleItem(
                nightVisionOn ? Material.LIGHT : Material.GRAY_CANDLE,
                "world-settings.night-vision",
                nightVisionOn
        ));

        inv.setItem(WORLD_TIME_SLOT, createTimeItem(currentTime));

        inv.setItem(DAYLIGHT_CYCLE_SLOT, createToggleItem(
                daylightCycleOn ? Material.CLOCK : Material.DAYLIGHT_DETECTOR,
                "world-settings.daylight-cycle",
                daylightCycleOn
        ));

        if (game instanceof MobArmyBattleGame mobArmyGame) {

            boolean randomizerOn = mobArmyGame.getBlockRandomizerManager()
                    .isGlobalRandomizerEnabled();

            boolean chestRandomizerOn = mobArmyGame.getWorldSettings()
                    .isChestRandomizerEnabled();

            inv.setItem(BLOCK_RANDOMIZER_SLOT, createItem(
                    randomizerOn ? Material.LIME_WOOL : Material.RED_WOOL,
                    createToggleName(mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.name"), randomizerOn),
                    Component.empty(),
                    createStatus(randomizerOn),
                    Component.empty(),
                    mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.description-1"),
                    mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.description-2")
            ));

            inv.setItem(CHEST_RANDOMIZER_SLOT, createItem(
                    chestRandomizerOn ? Material.CHEST : Material.BARRIER,
                    createToggleName(mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.chest-randomizer.name"), chestRandomizerOn),
                    Component.empty(),
                    createStatus(chestRandomizerOn)
            ));

            inv.setItem(MOB_EXCLUSIONS_SLOT, createItem(
                    Material.SPAWNER,
                    mobArmyGame.getLanguageManager().getComponent(
                                    "world-settings-gui.block-randomizer.exclusions.name")
                            .colorIfAbsent(TextColor.color(GUI_BUTTON)),
                    Component.empty(),
                    mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.exclusions.description-1"),
                    mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.exclusions.description-2")
            ));

            inv.setItem(RANDOMIZER_RESET_SLOT, createItem(
                    Material.TNT,
                    mobArmyGame.getLanguageManager().getComponent(
                                    "world-settings-gui.block-randomizer.reset.name")
                            .colorIfAbsent(TextColor.color(GUI_RESET)),
                    Component.empty(),
                    mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.reset.description-1"),
                    mobArmyGame.getLanguageManager().getComponent(
                            "world-settings-gui.block-randomizer.reset.description-2")
            ));
        }

        inv.setItem(BACK_SLOT, createBackButton());

        player.openInventory(inv);
    }

    private ItemStack createItem(
            Material material,
            Component name,
            Component... loreLines
    ) {

        // GUIUtils übernimmt die gemeinsame Item-Erstellung.
        // Der Component-Name bleibt erhalten, damit mehrere Farben möglich sind.
        ItemStack item = GUIUtils.createItem(
                material, "", TextColor.color(GUI_BUTTON), loreLines
        );

        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.displayName(name
                    .decoration(TextDecoration.ITALIC, false)
                    .decoration(TextDecoration.BOLD, false));
            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack createToggleItem(
            Material material,
            String namePath,
            boolean state
    ) {

        Component name = createToggleName(
                Component.text(lang(namePath), TextColor.color(GUI_BUTTON)),
                state
        );

        return createItem(
                material,
                name,
                Component.empty(),
                createStatus(state)
        );
    }

    private Component createToggleName(Component name, boolean state) {

        return Component.empty()
                .append(Component.text(getStateText(state), getStateColor(state)))
                .append(Component.text(" - ", TextColor.color(GUI_DESCRIPTION)))
                .append(name.colorIfAbsent(TextColor.color(GUI_BUTTON)));
    }

    private Component createStatus(boolean state) {

        String stateText = getStateText(state);

        return colorValue(
                plugin.getLanguageManager().get(
                        "world-settings.state.status", "state", stateText),
                stateText,
                TextColor.color(GUI_DESCRIPTION),
                getStateColor(state)
        );
    }

    private String getStateText(boolean state) {
        return lang(state ? "world-settings.state.on" : "world-settings.state.off");
    }

    private TextColor getStateColor(boolean state) {
        return TextColor.color(state ? GUI_ENABLED : GUI_DISABLED);
    }

    private ItemStack createDifficultyItem(String difficulty) {

        Material material = getDifficultyMaterial(difficulty);
        String difficultyName = getDifficultyName(difficulty);

        TextColor difficultyColor = TextColor.color(switch (difficulty.toLowerCase(Locale.ROOT)) {
            case "peaceful" -> SOFT_WHITE;
            case "easy" -> GUI_ENABLED;
            case "hard" -> GUI_RESET;
            case "ultra-hardcore" -> PURPLE;
            case "ultra-ultra-hardcore" -> DARK_GREY;
            default -> YELLOW;
        });

        return createItem(
                material,
                colorValue(
                        plugin.getLanguageManager().get(
                                "world-settings.difficulty.title", "difficulty", difficultyName),
                        difficultyName,
                        TextColor.color(GUI_BUTTON),
                        difficultyColor
                ),
                Component.empty(),
                Component.text(lang("world-settings.difficulty.click"),
                        TextColor.color(GUI_CLICK_HINT))
        );
    }

    private ItemStack createTimeItem(long currentTime) {

        String phaseKey;
        Material material;
        TextColor phaseColor;

        if (currentTime < 6000) {
            phaseKey = "morning";
            material = Material.ORANGE_WOOL;
            phaseColor = TextColor.color(ORANGE);

        } else if (currentTime < 12000) {
            phaseKey = "noon";
            material = Material.YELLOW_WOOL;
            phaseColor = TextColor.color(YELLOW);

        } else if (currentTime < 18000) {
            phaseKey = "evening";
            material = Material.RED_WOOL;
            phaseColor = TextColor.color(BLOOD_ORANGE);

        } else {
            phaseKey = "night";
            material = Material.BLUE_WOOL;
            phaseColor = TextColor.color(LIGHT_BLUE);
        }

        String phase = lang("world-settings.time." + phaseKey);

        return createItem(
                material,
                colorValue(
                        plugin.getLanguageManager().get(
                                "world-settings.time.title", "phase", phase),
                        phase,
                        TextColor.color(GUI_BUTTON),
                        phaseColor
                ),
                Component.empty(),
                Component.text(lang("world-settings.time.click"),
                        TextColor.color(GUI_CLICK_HINT))
        );
    }

    private ItemStack createBackButton() {
        return GUIUtils.createBackButton(lang("world-settings.back.name"));
    }

    private Material getFrameMaterial(ChallengeGame game) {

        return switch (game.getId().toLowerCase(Locale.ROOT)) {
            case "mobarmybattle" -> Material.PURPLE_STAINED_GLASS_PANE;
            case "levelborder" -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
            case "levelblock" -> Material.LIME_STAINED_GLASS_PANE;
            case "chunkrandomizer" -> Material.ORANGE_STAINED_GLASS_PANE;
            default -> Material.GRAY_STAINED_GLASS_PANE;
        };
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!(event.getView()
                .getTopInventory()
                .getHolder()
                instanceof WorldSettingsHolder)) {
            return;
        }

        event.setCancelled(true);

        int slot = event.getRawSlot();

        if (slot < 0
                || slot >= event.getView()
                .getTopInventory()
                .getSize()) {
            return;
        }

        ChallengeGame game =
                plugin.getGameManager()
                        .getSelectedGame();

        if (game == null || !game.isLoaded()) {
            player.closeInventory();
            return;
        }

        GameWorldSettingsManager settings =
                game.getWorldSettingsManager();

        boolean reopen = true;

        switch (slot) {

            case DIFFICULTY_SLOT -> {
                Sounds.playClick(player);
                nextDifficulty(settings);
            }

            case MOB_SPAWNING_SLOT -> {
                Sounds.playClick(player);
                settings.setMobSpawning(
                        !settings.isMobSpawningEnabled()
                );
            }

            case KEEP_INVENTORY_SLOT -> {
                Sounds.playClick(player);
                settings.setKeepInventory(
                        !settings.isKeepInventoryEnabled()
                );
            }

            case NIGHT_VISION_SLOT -> {
                Sounds.playClick(player);
                settings.setNightVisionEnabled(
                        !settings.isNightVisionEnabled()
                );
            }

            case WORLD_TIME_SLOT -> {
                Sounds.playClick(player);
                nextWorldTime(settings);
            }

            case DAYLIGHT_CYCLE_SLOT -> {
                Sounds.playClick(player);
                settings.setDaylightCycle(
                        !settings.isDaylightCycleEnabled()
                );
            }

            case BLOCK_RANDOMIZER_SLOT -> {

                if (!(game instanceof MobArmyBattleGame mobArmyGame)) {
                    return;
                }

                Sounds.playClick(player);

                mobArmyGame.getWorldSettings()
                        .toggleRandomizer();

                boolean newState =
                        mobArmyGame.getWorldSettings()
                                .isRandomizerEnabled();

                mobArmyGame.getBlockRandomizerManager()
                        .setGlobalRandomizerEnabled(newState);

                broadcast(
                        newState
                                ? mobArmyGame.getLanguageManager()
                                .getComponent(
                                        "world-settings-gui.block-randomizer.enabled"
                                )
                                : mobArmyGame.getLanguageManager()
                                .getComponent(
                                        "world-settings-gui.block-randomizer.disabled"
                                )
                );
            }

            case CHEST_RANDOMIZER_SLOT -> {

                if (!(game instanceof MobArmyBattleGame mobArmyGame)) {
                    return;
                }

                Sounds.playClick(player);

                mobArmyGame.getWorldSettings()
                        .toggleChestRandomizer();

                boolean newState =
                        mobArmyGame.getWorldSettings()
                                .isChestRandomizerEnabled();

                broadcast(
                        newState
                                ? mobArmyGame.getLanguageManager()
                                .getComponent(
                                        "world-settings-gui.chest-randomizer.enabled"
                                )
                                : mobArmyGame.getLanguageManager()
                                .getComponent(
                                        "world-settings-gui.chest-randomizer.disabled"
                                )
                );
            }

            case MOB_EXCLUSIONS_SLOT -> {

                if (!(game instanceof MobArmyBattleGame mobArmyGame)) {
                    return;
                }

                Sounds.playClick(player);

                mobArmyGame.getSpawnEggGUI()
                        .openGUI(player);

                reopen = false;
            }

            case RANDOMIZER_RESET_SLOT -> {

                if (!(game instanceof MobArmyBattleGame mobArmyGame)) {
                    return;
                }

                Sounds.playReset(player);

                mobArmyGame.getBlockRandomizerManager()
                        .resetRandomizer();

                broadcast(
                        mobArmyGame.getLanguageManager()
                                .getComponent(
                                        "world-settings-gui.block-randomizer.reset.message"
                                )
                );
            }

            case BACK_SLOT -> {

                Sounds.playBack(player);
                reopen = false;

                Bukkit.getScheduler().runTask(plugin, () -> {

                    if (!player.isOnline()) return;

                    if (game.isLoaded()
                            && plugin.getGameManager().getSelectedGame() == game) {

                        game.openSettings(player);

                    } else {

                        player.closeInventory();
                    }
                });
            }
            default -> {
                return;
            }
        }

        if (slot == DIFFICULTY_SLOT
                || slot == MOB_SPAWNING_SLOT
                || slot == KEEP_INVENTORY_SLOT
                || slot == NIGHT_VISION_SLOT
                || slot == WORLD_TIME_SLOT
                || slot == DAYLIGHT_CYCLE_SLOT) {

            settings.save();
            settings.applyAll();
        }

        if (reopen) {
            Bukkit.getScheduler().runTaskLater(
                    plugin,
                    () -> open(player),
                    2L
            );
        }
    }

    @SuppressWarnings("unused")
    @EventHandler
    public void onDrag(InventoryDragEvent event) {

        if (!(event.getView()
                .getTopInventory()
                .getHolder()
                instanceof WorldSettingsHolder)) {
            return;
        }

        event.setCancelled(true);
    }

    private void nextDifficulty(
            GameWorldSettingsManager settings
    ) {

        settings.cycleDifficulty();
    }

    private Material getDifficultyMaterial(
            String difficulty
    ) {

        return switch (difficulty.toLowerCase(Locale.ROOT)) {

            case "peaceful" -> Material.WHITE_WOOL;

            case "easy" -> Material.LIME_WOOL;

            case "hard" -> Material.RED_WOOL;

            case "ultra-hardcore" -> Material.PURPLE_WOOL;

            case "ultra-ultra-hardcore" -> Material.BLACK_WOOL;

            default -> Material.YELLOW_WOOL;
        };
    }

    private String getDifficultyName(
            String difficulty
    ) {

        return switch (difficulty.toLowerCase(Locale.ROOT)) {

            case "peaceful" ->
                    plugin.getLanguageManager()
                            .get("world-settings.difficulty.peaceful");

            case "easy" ->
                    plugin.getLanguageManager()
                            .get("world-settings.difficulty.easy");

            case "hard" ->
                    plugin.getLanguageManager()
                            .get("world-settings.difficulty.hard");

            case "ultra-hardcore" ->
                    plugin.getLanguageManager()
                            .get("world-settings.difficulty.ultra-hardcore");

            case "ultra-ultra-hardcore" ->
                    plugin.getLanguageManager()
                            .get("world-settings.difficulty.ultra-ultra-hardcore");

            default ->
                    plugin.getLanguageManager()
                            .get("world-settings.difficulty.normal");
        };
    }

    private void broadcast(
            Component message
    ) {

        for (Player player :
                Bukkit.getOnlinePlayers()) {

            player.sendMessage(message);
        }
    }

    private void nextWorldTime(
            GameWorldSettingsManager settings
    ) {

        long current =
                settings.getWorldTime();

        long next;

        if (current < 6000) {
            next = 6000;

        } else if (current < 12000) {
            next = 12000;

        } else if (current < 18000) {
            next = 18000;

        } else {
            next = 0;
        }

        settings.setWorldTime(next);
    }
    private String lang(String path) {
        return plugin.getLanguageManager().get(path);
    }

    private Component colorValue(
            String text,
            String value,
            TextColor baseColor,
            TextColor valueColor
    ) {

        int index = value.isEmpty() ? -1 : text.lastIndexOf(value);

        if (index < 0) {
            return Component.text(text, baseColor);
        }

        return Component.empty()
                .append(Component.text(text.substring(0, index), baseColor))
                .append(Component.text(value, valueColor))
                .append(Component.text(text.substring(index + value.length()), baseColor));
    }
}