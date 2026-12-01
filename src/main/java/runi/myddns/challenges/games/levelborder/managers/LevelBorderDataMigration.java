package runi.myddns.challenges.games.levelborder.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import runi.myddns.challenges.core.files.PluginFileManager;

import java.io.File;
import java.io.IOException;
import java.util.logging.Logger;

public final class LevelBorderDataMigration {

    private LevelBorderDataMigration() {}

    public static void migrate(File file, JavaPlugin plugin, Logger logger) {
        if (!file.isFile()) return;

        YamlConfiguration config = new YamlConfiguration();
        config.options().parseComments(true);

        try {
            config.load(file);

            String old = "border.center";
            if (!config.isConfigurationSection(old)) return;

            if (!(config.get(old + ".x") instanceof Number)
                    || !(config.get(old + ".y") instanceof Number)
                    || !(config.get(old + ".z") instanceof Number)) {
                logger.warning("LevelBorder: Ungültige alte Center-Daten.");
                return;
            }

            String world = config.getString("border.world");
            if (!"world_levelborder".equals(world)) {
                logger.warning("LevelBorder: Unbekannte alte Center-Welt: " + world);
                return;
            }

            double x = config.getDouble(old + ".x");
            double y = config.getDouble(old + ".y");
            double z = config.getDouble(old + ".z");

            for (String name : new String[]{
                    "world_levelborder",
                    "world_levelborder_nether"
            }) {
                String target = "border.centers." + name;

                if (config.isConfigurationSection(target)) continue;

                config.set(target + ".x", x);
                config.set(target + ".y", y);
                config.set(target + ".z", z);
            }

            config.set("border.center", null);
            config.set("border.world", null);

            boolean backupSuccess = new PluginFileManager(plugin)
                    .backupFile("games/levelborder/gamedata.yml");

            if (!backupSuccess) {
                logger.warning("LevelBorder: Migration abgebrochen, Backup fehlgeschlagen.");
                return;
            }

            config.save(file);
            logger.info("LevelBorder: Alte Center-Daten erfolgreich migriert.");

        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            logger.severe("LevelBorder: Center-Migration fehlgeschlagen: "
                    + e.getMessage());
        }
    }
}
