package runi.myddns.challenges.core.gui;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import runi.myddns.challenges.ChallengeMain;

import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;

import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class LanguageSelectionGUI implements Listener {

    private static final int SIZE = 45;

    private static final int GERMAN_SLOT = 20;
    private static final int ENGLISH_SLOT = 24;
    private static final int BACK_SLOT = 40;

    private static class LanguageSelectionHolder implements InventoryHolder {

        private Inventory inventory;

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final ChallengeMain plugin;
    private final NamespacedKey actionKey;

    public LanguageSelectionGUI(ChallengeMain plugin) {
        this.plugin = plugin;
        this.actionKey = new NamespacedKey(plugin, "language_action");
    }

    public void open(Player player) {

        LanguageSelectionHolder holder = new LanguageSelectionHolder();

        Inventory inv = Bukkit.createInventory(
                holder,
                SIZE,
                lang("language-selection.title")
        );
        holder.inventory = inv;

        GUIUtils.fillFrame(inv, Material.PURPLE_STAINED_GLASS_PANE);

        inv.setItem(GERMAN_SLOT, createLanguageItem(
                lang("language-selection.german.name"),
                "de",
                1001.0f,
                lang("language-selection.german.description")
        ));

        inv.setItem(ENGLISH_SLOT, createLanguageItem(
                lang("language-selection.english.name"),
                "en",
                1002.0f,
                lang("language-selection.english.description")
        ));

        inv.setItem(
                BACK_SLOT,
                createBackButton()
        );

        player.openInventory(inv);
    }

    private ItemStack createLanguageItem(
            Component name,
            String languageId,
            float customModelData,
            Component... loreLines
    ) {
        ItemStack item = createItem(name, loreLines);

        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData()
                        .addFloat(customModelData)
                        .build()
        );

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, languageId);
        item.setItemMeta(meta);

        return item;
    }


    private ItemStack createItem(
            Component name,
            Component... loreLines
    ) {
        ItemStack item = GUIUtils.createItem(
                Material.PAPER,
                "",
                TextColor.color(GUI_BUTTON),
                loreLines
        );

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.displayName(name
                .colorIfAbsent(TextColor.color(GUI_BUTTON))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, false));

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createBackButton() {

        ItemStack item = GUIUtils.createBackButton(
                plugin.getLanguageManager().get("language-selection.back")
        );

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.getPersistentDataContainer().set(
                actionKey,
                PersistentDataType.STRING,
                "back"
        );

        item.setItemMeta(meta);
        return item;
    }


    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory inventory = event.getView().getTopInventory();

        if (!(inventory.getHolder() instanceof LanguageSelectionHolder)) {
            return;
        }

        event.setCancelled(true);

        if (event.getClickedInventory() != inventory) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || !clicked.hasItemMeta()) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        if (action == null) return;

        switch (action) {
            case "de" -> {
                Sounds.playClick(player);
                runMenuAction(player, inventory,
                        () -> setLanguage(player, "de", "language-selection.changed-de"));
            }
            case "en" -> {
                Sounds.playClick(player);
                runMenuAction(player, inventory,
                        () -> setLanguage(player, "en", "language-selection.changed-en"));
            }
            case "back" -> {
                Sounds.playBack(player);
                runMenuAction(player, inventory, player::closeInventory);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {

        if (event.getView().getTopInventory().getHolder()
                instanceof LanguageSelectionHolder) {
            event.setCancelled(true);
        }
    }

    private void runMenuAction(Player player, Inventory inventory, Runnable action) {

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()
                    || player.getOpenInventory().getTopInventory() != inventory) {
                return;
            }
            action.run();
        });
    }

    private void setLanguage(Player player, String language, String messagePath) {
        plugin.getLanguageManager().setLanguage(language);
        plugin.getLobbyDisplayManager().refreshLanguage();

        player.sendMessage(lang(messagePath));
        player.closeInventory();
    }

    private Component lang(String path) {
        return plugin.getLanguageManager().getComponent(path);
    }
}