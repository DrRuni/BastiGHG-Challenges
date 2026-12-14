package runi.myddns.challenges.games.chunkrandomizer.guis;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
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
import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;
import runi.myddns.challenges.games.chunkrandomizer.managers.GameSettingsManager.Difficulty;

import static runi.myddns.challenges.core.utils.DisplayColor.*;


public class DifficultySettingsGUI implements Listener {

    private static final int SIZE = 45;

    private static final int EASY_SLOT = 11;
    private static final int NORMAL_SLOT = 13;
    private static final int HARD_SLOT = 15;

    private static final int PROGRESSIVE_SLOT = 22;
    private static final int MOB_SETTINGS_SLOT = 29;
    private static final int BACK_SLOT = 40;

    private final ChunkRandomizerGame game;

    public DifficultySettingsGUI(ChunkRandomizerGame game) {
        this.game = game;
    }

    public void open(Player player) {

        if (!game.isLoaded()) return;
        if (game.getDataManager().getData() == null) return;

        MenuHolder holder = new MenuHolder();

        refresh(holder.getInventory());

        player.openInventory(holder.getInventory());
    }

    private void refresh(Inventory inventory) {

        inventory.clear();

        boolean progressiveEnabled = isProgressiveEnabled();

        GUIUtils.fillFrame(inventory, getFrameMaterial());

        inventory.setItem(EASY_SLOT, createDifficultyItem(
                Material.LIME_WOOL,
                "Leicht",
                TextColor.color(SOFT_LIME),
                Difficulty.EASY,
                "Einfache Herausforderung"
        ));

        inventory.setItem(NORMAL_SLOT, createDifficultyItem(
                Material.YELLOW_WOOL,
                "Normal",
                TextColor.color(YELLOW),
                Difficulty.NORMAL,
                "Ausgewogene Herausforderung"
        ));

        inventory.setItem(HARD_SLOT, createDifficultyItem(
                Material.RED_WOOL,
                "Schwer",
                TextColor.color(GUI_RESET),
                Difficulty.HARD,
                "Anspruchsvolle Herausforderung"
        ));

        inventory.setItem(PROGRESSIVE_SLOT, GUIUtils.createItem(
                progressiveEnabled
                        ? Material.BLAZE_POWDER
                        : Material.GUNPOWDER,
                "Progressive Schwierigkeit",
                TextColor.color(GUI_BUTTON),
                progressiveEnabled,

                Component.text("Die Wellen werden zunehmend")
                        .color(NamedTextColor.GRAY),

                Component.text("schwieriger.")
                        .color(NamedTextColor.GRAY),

                Component.empty(),

                Component.text("Status: ")
                        .color(NamedTextColor.GRAY)
                        .append(Component.text(
                                progressiveEnabled ? "AN" : "AUS",
                                TextColor.color(
                                        progressiveEnabled ? GUI_ENABLED : GUI_DISABLED
                                )
                        )),

                Component.empty(),

                Component.text("Klicken zum Umschalten")
                        .color(NamedTextColor.YELLOW)
        ));

        inventory.setItem(MOB_SETTINGS_SLOT, GUIUtils.createItem(
                Material.ZOMBIE_SPAWN_EGG,
                "Mob-Ausschluss",
                TextColor.color(GUI_BUTTON),
                false,

                Component.text("Bestimmte Mobs vom")
                        .color(NamedTextColor.GRAY),

                Component.text("Spawnen ausschließen.")
                        .color(NamedTextColor.GRAY),

                Component.empty(),

                Component.text("Klicken zum Öffnen")
                        .color(NamedTextColor.YELLOW)
        ));

        inventory.setItem(BACK_SLOT, GUIUtils.createBackButton());
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        Inventory inventory = event.getView().getTopInventory();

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

            case EASY_SLOT -> setDifficulty(Difficulty.EASY);

            case NORMAL_SLOT -> setDifficulty(Difficulty.NORMAL);

            case HARD_SLOT -> setDifficulty(Difficulty.HARD);

            case PROGRESSIVE_SLOT ->
                    setProgressiveEnabled(!isProgressiveEnabled());

            case MOB_SETTINGS_SLOT -> {

                Sounds.playClick(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {

                            if (player.isOnline()
                                    && game.isLoaded()
                                    && player.getOpenInventory()
                                    .getTopInventory() == inventory) {

                                game.getMobExclusionGUI().open(player);
                            }
                        }
                );

                return;
            }

            case BACK_SLOT -> {

                Sounds.playBack(player);

                Bukkit.getScheduler().runTask(
                        game.getPlugin(),
                        () -> {
                            if (player.isOnline()
                                    && game.isLoaded()
                                    && player.getOpenInventory()
                                    .getTopInventory() == inventory) {

                                game.getGameSettingsGUI().open(player);
                            }
                        }
                );

                return;
            }

            default -> {
                return;
            }
        }

        Sounds.playClick(player);

        // Alle geöffneten CR-Einstellungsmenüs aktualisieren
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {

            Inventory top = onlinePlayer
                    .getOpenInventory()
                    .getTopInventory();

            if (top.getHolder() instanceof MenuHolder) {
                refresh(top);
            }
        }

        game.getGameSettingsGUI().refreshOpenInventories();
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {

        if (event.getView().getTopInventory()
                .getHolder() instanceof MenuHolder) {

            event.setCancelled(true);
        }
    }

    private ItemStack createDifficultyItem(
            Material material,
            String name,
            TextColor color,
            Difficulty value,
            String description
    ) {

        boolean selected = getDifficulty() == value;

        return GUIUtils.createItem(
                selected ? material : Material.LIGHT_GRAY_WOOL,
                name,
                selected ? color : TextColor.color(GUI_INACTIVE),
                selected,

                Component.text(description)
                        .color(TextColor.color(GUI_DESCRIPTION)),

                Component.empty(),

                Component.text(
                        selected
                                ? "✔ Ausgewählt"
                                : "Klicken zum Auswählen",
                        TextColor.color(
                                selected
                                        ? GUI_ENABLED
                                        : GUI_CLICK_HINT
                        )
                )
        );
    }

    public Material getFrameMaterial() {

        return switch (getDifficulty()) {

            case EASY -> Material.LIME_STAINED_GLASS_PANE;

            case NORMAL -> Material.YELLOW_STAINED_GLASS_PANE;

            case HARD -> Material.RED_STAINED_GLASS_PANE;
        };
    }

    private static class MenuHolder implements InventoryHolder {

        private final Inventory inventory;

        private MenuHolder() {

            this.inventory = Bukkit.createInventory(
                    this,
                    SIZE,
                    GUIUtils.createTitle(
                            "ChunkRandomizer",
                            "Difficulty",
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
    public Difficulty getDifficulty() {
        return game.getGameSettingsManager().getDifficulty();
    }

    public boolean isProgressiveEnabled() {
        return game.getGameSettingsManager().isProgressiveEnabled();
    }

    public void setDifficulty(Difficulty difficulty) {
        game.getGameSettingsManager().setDifficulty(difficulty);
    }

    public void setProgressiveEnabled(boolean enabled) {
        game.getGameSettingsManager().setProgressiveEnabled(enabled);
    }
}
