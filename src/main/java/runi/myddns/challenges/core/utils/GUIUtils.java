package runi.myddns.challenges.core.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

import static runi.myddns.challenges.core.utils.DisplayColor.GUI_NAVIGATION;

public final class GUIUtils {

    private GUIUtils() {}

    public static ItemStack createItem(
            Material material,
            String name,
            TextColor color,
            Component... lore
    ) {

        return createItem(
                material,
                name,
                color,
                false,
                lore
        );
    }

    public static ItemStack createItem(
            Material material,
            String name,
            TextColor color,
            boolean glowing,
            Component... lore
    ) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) return item;

        meta.displayName(
                Component.text(name)
                        .color(color)
                        .decoration(TextDecoration.BOLD, false)
                        .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(
                Arrays.stream(lore)
                        .map(line -> line.decoration(
                                TextDecoration.ITALIC,
                                false
                        ))
                        .toList()
        );

        meta.setEnchantmentGlintOverride(glowing);

        meta.addItemFlags(
                ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_ENCHANTS,
                ItemFlag.HIDE_UNBREAKABLE
        );

        item.setItemMeta(meta);

        return item;
    }

    public static ItemStack createBackButton() {
        return createBackButton("Zurück");
    }

    public static ItemStack createBackButton(String name) {

        return createNavigationButton(
                Material.ARROW,
                name
        );
    }

    public static ItemStack createCloseButton() {
        return createCloseButton("Menü schließen");
    }

    public static ItemStack createCloseButton(String name) {

        return createNavigationButton(
                Material.BARRIER,
                name
        );
    }

    private static ItemStack createNavigationButton(
            Material material,
            String name
    ) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) return item;

        meta.displayName(
                Component.text(name)
                        .color(TextColor.color(GUI_NAVIGATION))
                        .decoration(TextDecoration.ITALIC, true)
                        .decoration(TextDecoration.BOLD, false)
        );

        item.setItemMeta(meta);

        return item;
    }

    public static void fillFrame(
            Inventory inventory,
            Material material
    ) {

        ItemStack filler = new ItemStack(material);
        ItemMeta meta = filler.getItemMeta();

        if (meta != null) {

            meta.displayName(Component.text(" "));

            filler.setItemMeta(meta);
        }

        int size = inventory.getSize();

        for (int slot = 0; slot < size; slot++) {

            if (slot < 9
                    || slot >= size - 9
                    || slot % 9 == 0
                    || slot % 9 == 8) {

                inventory.setItem(slot, filler);
            }
        }
    }

    public static Component createTitle(
            String gameName,
            String menuName,
            int startColor,
            int endColor
    ) {

        return ColorUtil.gradientText(
                        gameName,
                        startColor,
                        endColor
                )
                .append(
                        Component.text(
                                " » ",
                                NamedTextColor.BLACK
                        )
                )
                .append(
                        Component.text(
                                menuName,
                                NamedTextColor.BLACK
                        )
                );
    }
}
