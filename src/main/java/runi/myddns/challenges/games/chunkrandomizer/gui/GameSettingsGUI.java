package runi.myddns.challenges.games.chunkrandomizer.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import runi.myddns.challenges.core.utils.ColorUtil;
import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class GameSettingsGUI implements Listener {

    private static final int SIZE = 45;

    private static final int GAME_START_SLOT = 4;
    private static final int DIFFICULTY_SLOT = 20;
    private static final int WORLD_SETTINGS_SLOT = 22;
    private static final int RESET_SLOT = 24;
    private static final int CLOSE_SLOT = 40;

    private final ChunkRandomizerGame game;

    public GameSettingsGUI(ChunkRandomizerGame game) {
        this.game = game;
    }

    public void open(Player player) {

        if (!game.isLoaded()) return;
        if (game.getDataManager().getData() == null) return;

        MenuHolder holder = new MenuHolder();
        Inventory inventory = holder.getInventory();

        buildInventory(inventory);

        player.openInventory(inventory);
    }

    private void buildInventory(Inventory inventory) {

        inventory.clear();

        GUIUtils.fillFrame(inventory, game.getDifficultySettingsGUI().getFrameMaterial());

        // Event starten
        inventory.setItem(GAME_START_SLOT, GUIUtils.createItem(
                Material.ENCHANTED_GOLDEN_APPLE,
                "Event starten",
                TextColor.color(GUI_START),

                Component.empty(),

                ColorUtil.gradientText(
                        "ChunkRandomizer",
                        ORANGE,
                        BLOOD_ORANGE
                ).decorate(TextDecoration.BOLD),

                Component.empty(),

                Component.text("Passe deine Challenge an und")
                        .color(NamedTextColor.GRAY),

                Component.text("starte mit deinen Einstellungen.")
                        .color(NamedTextColor.GRAY),

                Component.empty(),

                Component.text("Klicken zum Starten")
                        .color(NamedTextColor.GREEN)
        ));

        inventory.setItem(
                DIFFICULTY_SLOT,
                createDifficultyButton()
        );

        inventory.setItem(WORLD_SETTINGS_SLOT, GUIUtils.createItem(
                Material.GRASS_BLOCK,
                "Welteinstellungen",
                TextColor.color(GUI_BUTTON),

                Component.text("Allgemeine Einstellungen")
                        .color(NamedTextColor.GRAY),

                Component.text("der Spielwelten anpassen.")
                        .color(NamedTextColor.GRAY),

                Component.empty(),

                Component.text("Klicken zum Öffnen")
                        .color(NamedTextColor.GREEN)
        ));

        inventory.setItem(RESET_SLOT, GUIUtils.createItem(
                Material.REDSTONE_BLOCK,
                game.getPlugin().getLanguageManager()
                        .get("world-settings.reset.name"),
                TextColor.color(GUI_RESET),

                Component.empty(),
                Component.text(game.getPlugin().getLanguageManager()
                                .get("world-settings.reset.description"),
                        NamedTextColor.GRAY)
        ));

        inventory.setItem(CLOSE_SLOT, GUIUtils.createCloseButton());
    }

    private ItemStack createDifficultyButton() {

        DifficultySettingsGUI settings =
                game.getDifficultySettingsGUI();

        String difficultyName = switch (
                settings.getDifficulty()
                ) {
            case EASY -> "Leicht";
            case NORMAL -> "Normal";
            case HARD -> "Schwer";
        };

        TextColor difficultyColor = switch (settings.getDifficulty()) {
            case EASY -> TextColor.color(SOFT_LIME);
            case NORMAL -> TextColor.color(YELLOW);
            case HARD -> TextColor.color(GUI_RESET);
        };

        boolean progressive =
                settings.isProgressiveEnabled();

        return GUIUtils.createItem(
                Material.DIAMOND_SWORD,
                "Schwierigkeitseinstellungen",
                TextColor.color(GUI_BUTTON),

                Component.text("Passe die Schwierigkeit")
                        .color(NamedTextColor.GRAY),

                Component.text("der Challenge an.")
                        .color(NamedTextColor.GRAY),

                Component.empty(),

                Component.text("Schwierigkeit: ")
                        .color(NamedTextColor.GRAY)
                        .append(Component.text(
                                difficultyName,
                                difficultyColor
                        )),

                Component.text("Progressive Schwierigkeit: ")
                        .color(TextColor.color(GUI_DESCRIPTION))
                        .append(Component.text(
                                progressive ? "AN" : "AUS",
                                TextColor.color(
                                        progressive ? GUI_ENABLED : GUI_DISABLED
                                )
                        )),

                Component.empty(),

                Component.text("Klicken zum Öffnen")
                        .color(NamedTextColor.GREEN)
        );
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        Inventory inventory =
                event.getView().getTopInventory();

        if (!(inventory.getHolder() instanceof MenuHolder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getClickedInventory() != inventory) {
            return;
        }

        switch (event.getRawSlot()) {

            case DIFFICULTY_SLOT -> {

                Sounds.playClick(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {

                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || player.getOpenInventory()
                                    .getTopInventory() != inventory) {
                                return;
                            }

                            game.getDifficultySettingsGUI()
                                    .open(player);
                        }
                );
            }

            case WORLD_SETTINGS_SLOT -> {

                Sounds.playClick(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {

                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || player.getOpenInventory()
                                    .getTopInventory() != inventory) {
                                return;
                            }

                            player.performCommand("worldsettings");
                        }
                );
            }

            case GAME_START_SLOT -> {

                Sounds.playGo(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {

                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || player.getOpenInventory()
                                    .getTopInventory() != inventory) {
                                return;
                            }

                            player.closeInventory();
                            player.performCommand("challenge start");
                        }
                );
            }

            case RESET_SLOT -> {

                Sounds.playClick(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {
                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || game.getPlugin().getGameManager()
                                    .getSelectedGame() != game
                                    || player.getOpenInventory()
                                    .getTopInventory() != inventory) {
                                return;
                            }

                            game.getPlugin().getWorldSettingsGUI()
                                    .openResetManagement(player);
                        }
                );
            }

            case CLOSE_SLOT -> {

                Sounds.playBack(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {
                            if (player.getOpenInventory()
                                    .getTopInventory() == inventory) {

                                player.closeInventory();
                            }
                        }
                );
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {

        if (event.getView().getTopInventory()
                .getHolder() instanceof MenuHolder) {

            event.setCancelled(true);
        }
    }

    public void refreshOpenInventories() {

        for (Player player : Bukkit.getOnlinePlayers()) {

            Inventory top = player.getOpenInventory()
                    .getTopInventory();

            if (top.getHolder() instanceof MenuHolder) {
                buildInventory(top);
            }
        }
    }

    private static class MenuHolder implements InventoryHolder {

        private final Inventory inventory;

        private MenuHolder() {

            this.inventory = Bukkit.createInventory(
                    this,
                    SIZE,
                    GUIUtils.createTitle(
                            "ChunkRandomizer",
                            "Settings",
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