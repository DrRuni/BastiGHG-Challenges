package runi.myddns.challenges.core.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.game.ChallengeGame;
import runi.myddns.challenges.core.utils.GUIUtils;
import runi.myddns.challenges.core.utils.Sounds;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.levelborder.LevelBorderGame;
import runi.myddns.challenges.games.mobarmybattle.MobArmyBattleGame;

import java.util.ArrayList;
import java.util.List;

import java.util.Locale;

import static runi.myddns.challenges.core.utils.ColorUtil.gradientText;
import static runi.myddns.challenges.core.utils.DisplayColor.*;

public class ResetManagementGUI implements Listener {

    private static class ResetManagementHolder
            implements InventoryHolder {

        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final ChallengeMain plugin;

    private Component getGameTitle(ChallengeGame game) {

        String gameName = game.getDisplayName();

        return switch (game.getId().toLowerCase(Locale.ROOT)) {

            case "mobarmybattle" -> gradientText(
                    gameName,
                    BRIGHT_RED,
                    BLUE
            );

            case "levelborder" -> gradientText(
                    gameName,
                    LIGHT_BLUE,
                    DEEP_BLUE
            );

            case "levelblock" -> gradientText(
                    gameName,
                    LIME,
                    DARK_GREEN
            );

            case "chunkrandomizer" -> gradientText(
                    gameName,
                    ORANGE,
                    BLOOD_ORANGE
            );

            default -> gradientText(
                    gameName,
                    WHITE,
                    LIGHT_GREY
            );
        };
    }

    public ResetManagementGUI(
            ChallengeMain plugin
    ) {
        this.plugin = plugin;

        Bukkit.getPluginManager()
                .registerEvents(
                        this,
                        plugin
                );
    }

    public void open(
            Player player
    ) {

        ChallengeGame game =
                plugin.getGameManager()
                        .getSelectedGame();

        if (game == null
                || !game.isLoaded()) {

            player.closeInventory();

            player.sendMessage(
                    plugin.getLanguageManager()
                            .getComponent("reset-management.load-first")
            );

            return;
        }

        if (!game.getId().equalsIgnoreCase("levelborder")
                && !game.getId().equalsIgnoreCase("levelblock")
                && !game.getId().equalsIgnoreCase("mobarmybattle")
                && !game.getId().equalsIgnoreCase("chunkrandomizer")) {

            player.sendMessage(
                    plugin.getLanguageManager()
                            .getComponent("reset-management.unsupported-game")
            );

            return;
        }

        ResetManagementHolder holder = new ResetManagementHolder();

        Inventory inventory =
                Bukkit.createInventory(
                        holder,
                        27,
                        Component.text(
                                plugin.getLanguageManager()
                                        .get("reset-management.title-prefix"),
                                NamedTextColor.BLACK
                        ).append(
                                getGameTitle(game)
                        )
                );

        holder.setInventory(inventory);

        if (game instanceof MobArmyBattleGame) {
            inventory.setItem(10, createItem(
                    Material.EXPERIENCE_BOTTLE,
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.progress.name"),
                    NamedTextColor.GOLD,
                    "",
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.progress.description")
            ));

            inventory.setItem(12, createItem(
                    Material.GRASS_BLOCK,
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.teamworlds.name"),
                    NamedTextColor.YELLOW,
                    "",
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.teamworlds.description")
            ));

            inventory.setItem(14, createItem(
                    Material.IRON_SWORD,
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.arena.name"),
                    NamedTextColor.RED,
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.arena.line-1"),
                    "",
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.arena.line-2"),
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.arena.line-3")
            ));

            inventory.setItem(16, createItem(
                    Material.TNT,
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.all.name"),
                    NamedTextColor.DARK_RED,
                    "",
                    plugin.getLanguageManager().get("reset-management.mobarmybattle.all.description")
            ));

        } else if (game instanceof LevelBorderGame) {

            inventory.setItem(11, createItem(
                    Material.PLAYER_HEAD,
                    plugin.getLanguageManager().get("reset-management.levelborder.player.name"),
                    NamedTextColor.AQUA,
                    plugin.getLanguageManager().get("reset-management.levelborder.player.line-1"),
                    plugin.getLanguageManager().get("reset-management.levelborder.player.line-2")
            ));

            inventory.setItem(15, createItem(
                    Material.TNT,
                    plugin.getLanguageManager().get("reset-management.levelborder.world.name"),
                    NamedTextColor.RED,
                    plugin.getLanguageManager().get("reset-management.levelborder.world.line-1"),
                    plugin.getLanguageManager().get("reset-management.levelborder.world.line-2")
            ));

        } else if (game.getId().equalsIgnoreCase("levelblock")) {

            inventory.setItem(11, createItem(
                    Material.PLAYER_HEAD,
                    plugin.getLanguageManager().get("reset-management.levelblock.player.name"),
                    NamedTextColor.AQUA,
                    plugin.getLanguageManager().get("reset-management.levelblock.player.line-1"),
                    plugin.getLanguageManager().get("reset-management.levelblock.player.line-2")
            ));

            inventory.setItem(15, createItem(
                    Material.TNT,
                    plugin.getLanguageManager().get("reset-management.levelblock.world.name"),
                    NamedTextColor.RED,
                    plugin.getLanguageManager().get("reset-management.levelblock.world.line-1"),
                    plugin.getLanguageManager().get("reset-management.levelblock.world.line-2")
            ));

        } else if (game.getId().equalsIgnoreCase("chunkrandomizer")) {

            inventory.setItem(11, createItem(
                    Material.REDSTONE,
                    plugin.getLanguageManager().get("reset-management.data.name"),
                    NamedTextColor.GOLD,
                    plugin.getLanguageManager().get("reset-management.data.line-1"),
                    plugin.getLanguageManager().get("reset-management.data.line-2")
            ));

            inventory.setItem(15, createItem(
                    Material.TNT,
                    plugin.getLanguageManager().get("reset-management.all.name"),
                    NamedTextColor.RED,
                    plugin.getLanguageManager().get("reset-management.all.line-1"),
                    plugin.getLanguageManager().get("reset-management.all.line-2"),
                    plugin.getLanguageManager().get("reset-management.all.line-3")
            ));
        }

        inventory.setItem(
                22,
                GUIUtils.createBackButton(
                        plugin.getLanguageManager()
                                .get("reset-management.back.name")
                )
        );

        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(
            InventoryClickEvent event
    ) {

        if (!(event.getWhoClicked()
                instanceof Player player)) {
            return;
        }

        if (!(event.getView()
                .getTopInventory()
                .getHolder()
                instanceof ResetManagementHolder)) {
            return;
        }

        event.setCancelled(true);

        int slot =
                event.getRawSlot();

        if (slot < 0
                || slot >= event.getView()
                .getTopInventory()
                .getSize()) {
            return;
        }

        ChallengeGame game =
                plugin.getGameManager()
                        .getSelectedGame();

        if (game == null
                || !game.isLoaded()) {

            Inventory inventory = event.getView().getTopInventory();
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()
                        && player.getOpenInventory().getTopInventory() == inventory) {
                    player.closeInventory();
                }
            });
            return;
        }

        // Zurück zum jeweiligen GameSettingsGUI
        if (slot == 22) {
            Sounds.playBack(player);
            Inventory inventory = event.getView().getTopInventory();

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()
                        || player.getOpenInventory().getTopInventory() != inventory) {
                    return;
                }

                if (game.isLoaded()
                        && plugin.getGameManager().getSelectedGame() == game) {
                    game.openSettings(player);
                } else {
                    player.closeInventory();
                }
            });
            return;
        }

        if (game instanceof MobArmyBattleGame mab) {
            if (slot != 10 && slot != 12 && slot != 14 && slot != 16) return;

            Sounds.playClick(player);

            switch (slot) {
                case 10 -> plugin.getVoteManager().startVote(
                        game.getDisplayName(),
                        plugin.getLanguageManager().get("reset-management.mobarmybattle.progress.name"),
                        () -> mab.getEventManager().resetGame()
                );
                case 12 -> plugin.getVoteManager().startVote(
                        game.getDisplayName(),
                        plugin.getLanguageManager().get("reset-management.mobarmybattle.teamworlds.name"),
                        () -> mab.getWorldManager().resetTeamWorlds()
                );
                case 14 -> plugin.getVoteManager().startVote(
                        game.getDisplayName(),
                        plugin.getLanguageManager().get("reset-management.mobarmybattle.arena.name"),
                        () -> plugin.getGameResetManager().resetSelectedWorlds(
                                mab,
                                List.of(GameWorldDefinition.MOB_ARMY_ARENA),
                                () -> mab.getArenaManager().resetArena(),
                                () -> mab.getArenaConfig().reload()
                        )
                );
                case 16 -> plugin.getVoteManager().startVote(
                        game.getDisplayName(),
                        plugin.getLanguageManager().get("reset-management.mobarmybattle.all.name"),
                        () -> plugin.getGameResetManager().resetWorlds(mab)
                );
                default -> { }
            }
            return;
        }

        switch (slot) {

            case 11 -> {

                Sounds.playClick(player);

                if (game instanceof LevelBorderGame) {
                    Bukkit.dispatchCommand(player, "levelborder reset gamedata");

                } else if (game.getId().equalsIgnoreCase("levelblock")) {
                    Bukkit.dispatchCommand(player, "levelblock reset gamedata");

                } else if (game.getId().equalsIgnoreCase("chunkrandomizer")) {
                    Bukkit.dispatchCommand(player, "chunkrandomizer reset gamedata");
                }
            }

            case 15 -> {

                Sounds.playClick(player);

                if (game.getId().equalsIgnoreCase("levelborder")) {
                    Bukkit.dispatchCommand(player, "levelborder reset world");

                } else if (game.getId().equalsIgnoreCase("levelblock")) {
                    Bukkit.dispatchCommand(player, "levelblock reset world");

                } else if (game.getId().equalsIgnoreCase("chunkrandomizer")) {
                    Bukkit.dispatchCommand(player, "chunkrandomizer reset world");
                }
            }

            default -> { }
        }
    }

    @SuppressWarnings("unused")
    @EventHandler
    public void onDrag(
            InventoryDragEvent event
    ) {

        if (!(event.getView()
                .getTopInventory()
                .getHolder()
                instanceof ResetManagementHolder)) {
            return;
        }

        event.setCancelled(true);
    }

    private static final int MAX_LORE_LINE_LENGTH = 42;

    private ItemStack createItem(
            Material material,
            String name,
            NamedTextColor color,
            String... lore
    ) {

        List<Component> wrappedLore = new ArrayList<>();
        for (String line : lore) {
            addWrappedLore(wrappedLore, line);
        }

        return GUIUtils.createItem(
                material,
                name,
                color,
                wrappedLore.toArray(Component[]::new)
        );
    }

    private void addWrappedLore(List<Component> output, String text) {
        if (text == null || text.isBlank()) {
            output.add(Component.empty());
            return;
        }

        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isBlank()) {
                output.add(Component.empty());
                continue;
            }

            StringBuilder line = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                if (!line.isEmpty() && line.length() + 1 + word.length() > MAX_LORE_LINE_LENGTH) {
                    output.add(Component.text(line.toString(), NamedTextColor.GRAY));
                    line.setLength(0);
                }
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
            if (!line.isEmpty()) {
                output.add(Component.text(line.toString(), NamedTextColor.GRAY));
            }
        }
    }

}
