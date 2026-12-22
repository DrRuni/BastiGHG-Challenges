package runi.myddns.challenges.core.game.info;

import org.bukkit.configuration.file.YamlConfiguration;
import runi.myddns.challenges.ChallengeMain;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class GameInfoManager {

    private final ChallengeMain plugin;

    public GameInfoManager(ChallengeMain plugin) {
        this.plugin = plugin;
    }

    public List<String> getDescription(String gameId) {

        List<String> lines = readReadme(gameId);

        List<String> result = new ArrayList<>();

        boolean started = false;

        for (String line : lines) {

            if (line.startsWith("# ")) {
                started = true;
                continue;
            }

            if (!started) {
                continue;
            }

            if (line.startsWith("## ")) {
                break;
            }

            if (line.startsWith(">")) {
                continue;
            }

            String text = cleanLine(line);

            if (!text.isBlank()) {
                result.add(text);
            }
        }

        return result;
    }

    public List<String> getFeatures(String gameId) {
        return getSection(gameId, isGerman() ? "Funktionen" : "Features");
    }

    public List<String> getCommands(String gameId) {
        return getSection(gameId, isGerman() ? "Befehle" : "Commands");
    }

    private boolean isGerman() {
        return plugin.getLanguageManager()
                .getCurrentLanguage().equalsIgnoreCase("de");
    }

    public String getVersion(String gameId) {

        try (InputStream stream = plugin.getResource("plugin.yml")) {

            if (stream == null) return "Unknown";

            var config = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)
            );

            return config.getString("game-versions." + gameId, "Unknown");

        } catch (Exception ex) {
            plugin.getLogger().warning("Could not read game version: " + gameId);
            return "Unknown";
        }
    }

    private List<String> getSection(
            String gameId,
            String section
    ) {

        List<String> lines =
                readReadme(gameId);

        List<String> result =
                new ArrayList<>();

        boolean inside =
                false;

        for (String line : lines) {

            if (line.equalsIgnoreCase(
                    "## " + section
            )) {
                inside = true;
                continue;
            }

            if (inside
                    && line.startsWith("## ")) {
                break;
            }

            if (!inside) {
                continue;
            }

            if (line.isBlank()) {
                continue;
            }

            if (line.equals("```text")
                    || line.equals("```")) {
                continue;
            }

            String text = cleanLine(line);

            if (!text.isBlank()) {
                result.add(text);
            }
        }

        return result;
    }

    private List<String> readReadme(
            String gameId
    ) {

        String gameName = switch (gameId.toLowerCase(java.util.Locale.ROOT)) {
            case "mobarmybattle" -> "MobArmyBattle";
            case "levelborder" -> "LevelBorder";
            case "levelblock" -> "LevelBlock";
            case "chunkrandomizer" -> "ChunkRandomizer";
            default -> gameId;
        };

        String path = "docs/game-readmes/README-"
                + gameName
                + (isGerman() ? "-de" : "")
                + ".md";

        InputStream inputStream =
                plugin.getResource(path);

        if (inputStream == null) {

            plugin.getLogger().warning(
                    "README not found: "
                            + path
            );

            return List.of();
        }

        List<String> lines =
                new ArrayList<>();

        try (
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        inputStream,
                                        StandardCharsets.UTF_8
                                )
                        )
        ) {

            String line;

            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }

        } catch (Exception exception) {

            plugin.getLogger().warning(
                    "Could not read README: "
                            + path
            );
        }

        return lines;
    }

    private String cleanLine(String line) {

        String text = line.trim();

        if (text.startsWith("<")
                || text.startsWith("![")
                || text.startsWith(">")
                || text.startsWith("```")
                || text.equals("-")
                || text.equals("---")) {
            return "";
        }

        return text
                .replace("**", "")
                .replace("`", "")
                .replaceFirst("^#{3,4}\\s+", "")
                .replaceFirst("^-\\s+", "")
                .trim();
    }
}
