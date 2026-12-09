package runi.myddns.challenges.games.levelborder.gui;

import net.kyori.adventure.text.Component;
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
import org.jetbrains.annotations.NotNull;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.utils.ColorUtil;
import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.games.levelborder.LevelBorderGame;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class GameSettingsGUI implements Listener {

    private static final int SIZE = 45;

    private static final int GAME_START_SLOT = 4;
    private static final int WORLD_SETTINGS_SLOT = 20;
    private static final int RESET_SLOT = 24;
    private static final int CLOSE_SLOT = 40;

    private final ChallengeMain plugin;
    private final LevelBorderGame game;

    public GameSettingsGUI(ChallengeMain plugin, LevelBorderGame game) {
        this.plugin = plugin;
        this.game = game;
    }

    public void open(Player player) {

        if (!game.isLoaded()) return;
        if (plugin.getGameManager().getSelectedGame() != game) return;

        MenuHolder holder = new MenuHolder();
        Inventory inventory = holder.getInventory();

        buildInventory(inventory);

        player.openInventory(inventory);
    }

    private void buildInventory(Inventory inventory) {

        inventory.clear();

        GUIUtils.fillFrame(inventory, Material.LIGHT_BLUE_STAINED_GLASS_PANE);

        // Event starten
        inventory.setItem(GAME_START_SLOT, GUIUtils.createItem(
                Material.ENCHANTED_GOLDEN_APPLE,
                "Event starten",
                TextColor.color(GUI_START),

                Component.empty(),

                ColorUtil.gradientText(
                        "LevelBorder",
                        LIGHT_BLUE,
                        DEEP_BLUE
                ).decorate(TextDecoration.BOLD),

                Component.empty(),

                Component.text("Passe deine Challenge an und")
                        .color(TextColor.color(GUI_DESCRIPTION)),

                Component.text("starte mit deinen Einstellungen.")
                        .color(TextColor.color(GUI_DESCRIPTION)),

                Component.empty(),

                Component.text("Klicken zum Starten")
                        .color(TextColor.color(GUI_CLICK_HINT))
        ));

        inventory.setItem(WORLD_SETTINGS_SLOT, GUIUtils.createItem(
                Material.GRASS_BLOCK,
                "Welteinstellungen",
                TextColor.color(GUI_BUTTON),

                Component.text("Allgemeine Einstellungen")
                        .color(TextColor.color(GUI_DESCRIPTION)),

                Component.text("der Spielwelten anpassen.")
                        .color(TextColor.color(GUI_DESCRIPTION)),

                Component.empty(),

                Component.text("Klicken zum Öffnen")
                        .color(TextColor.color(GUI_CLICK_HINT))
        ));

        inventory.setItem(RESET_SLOT, GUIUtils.createItem(
                Material.REDSTONE_BLOCK,
                plugin.getLanguageManager()
                        .get("world-settings.reset.name"),
                TextColor.color(GUI_RESET),

                Component.empty(),
                Component.text(plugin.getLanguageManager()
                                .get("world-settings.reset.description"),
                        TextColor.color(GUI_DESCRIPTION))
        ));

        inventory.setItem(CLOSE_SLOT, GUIUtils.createCloseButton());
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

            case WORLD_SETTINGS_SLOT -> {

                Sounds.playClick(player);

                Bukkit.getScheduler().runTask(
                        plugin,
                        () -> {

                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || plugin.getGameManager().getSelectedGame() != game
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
                        plugin,
                        () -> {

                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || plugin.getGameManager().getSelectedGame() != game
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
                        plugin,
                        () -> {
                            if (!player.isOnline()
                                    || !game.isLoaded()
                                    || plugin.getGameManager()
                                    .getSelectedGame() != game
                                    || player.getOpenInventory()
                                    .getTopInventory() != inventory) {
                                return;
                            }

                            plugin.getWorldSettingsGUI()
                                    .openResetManagement(player);
                        }
                );
            }

            case CLOSE_SLOT -> {

                Sounds.playBack(player);

                Bukkit.getScheduler().runTask(
                        plugin,
                        () -> {
                            if (player.isOnline()
                                    && player.getOpenInventory()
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
                            "LevelBorder",
                            "Settings",
                            LIGHT_BLUE,
                            DEEP_BLUE
                    )
            );
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}

