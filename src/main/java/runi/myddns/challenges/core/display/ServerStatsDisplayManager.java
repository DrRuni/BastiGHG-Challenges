
package runi.myddns.challenges.core.display;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public final class ServerStatsDisplayManager {

    private final JavaPlugin plugin;
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private final Set<UUID> enabledFor = new HashSet<>();
    private BukkitTask task;

    public ServerStatsDisplayManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (task != null) return;

        task = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::update,
                20L,
                20L
        );
    }

    private void update() {
        double tps = Math.min(20.0, Bukkit.getTPS()[0]);
        double mspt = Bukkit.getAverageTickTime();

        NamedTextColor tpsColor = tps >= 19.0
                ? NamedTextColor.GREEN
                : tps >= 18.0
                  ? NamedTextColor.YELLOW
                  : NamedTextColor.RED;

        NamedTextColor msptColor = mspt < 40.0
                ? NamedTextColor.GREEN
                : mspt <= 50.0
                  ? NamedTextColor.YELLOW
                  : NamedTextColor.RED;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!enabledFor.contains(player.getUniqueId())) continue;

            int ping = player.getPing();

            NamedTextColor pingColor = ping < 80
                    ? NamedTextColor.GREEN
                    : ping <= 150
                      ? NamedTextColor.YELLOW
                      : NamedTextColor.RED;

            Component title = Component
                    .text(String.format(Locale.US, "TPS %.1f", tps), tpsColor)
                    .append(Component.text("  |  ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(
                            String.format(Locale.US, "MSPT %.1f", mspt),
                            msptColor
                    ))
                    .append(Component.text("  |  ", NamedTextColor.DARK_GRAY))
                    .append(Component.text("PING " + ping + " ms", pingColor));

            BossBar bar = bossBars.get(player.getUniqueId());

            if (bar == null) {
                bar = BossBar.bossBar(
                        title,
                        1.0f,
                        BossBar.Color.GREEN,
                        BossBar.Overlay.PROGRESS
                );

                bossBars.put(player.getUniqueId(), bar);
                player.showBossBar(bar);
            } else {
                bar.name(title);
            }
        }

        bossBars.entrySet().removeIf(entry -> {
            Player player = Bukkit.getPlayer(entry.getKey());

            if (player != null && player.isOnline()) {
                return false;
            }

            if (player != null) {
                player.hideBossBar(entry.getValue());
            }

            return true;
        });
    }

    public boolean toggle(Player player) {
        UUID id = player.getUniqueId();

        if (enabledFor.remove(id)) {
            BossBar bar = bossBars.remove(id);

            if (bar != null) {
                player.hideBossBar(bar);
            }

            return false;
        }

        enabledFor.add(id);
        update();
        return true;
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }

        for (Map.Entry<UUID, BossBar> entry : bossBars.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());

            if (player != null) {
                player.hideBossBar(entry.getValue());
            }
        }

        bossBars.clear();
    }
}
