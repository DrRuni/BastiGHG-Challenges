
package runi.myddns.challenges.core.commands;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import runi.myddns.challenges.core.display.ServerStatsDisplayManager;

public final class ServerStatsCommand implements Listener {

    private final ServerStatsDisplayManager displayManager;

    public ServerStatsCommand(ServerStatsDisplayManager displayManager) {
        this.displayManager = displayManager;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!event.getMessage().trim().equalsIgnoreCase("/laghud")) return;

        event.setCancelled(true);

        Player player = event.getPlayer();

        if (!player.isOp()) {
            player.sendMessage("§cUnbekannter Befehl.");
            return;
        }

        boolean visible = displayManager.toggle(player);

        player.sendMessage(
                visible
                        ? "§7Serveranzeige: §aAN"
                        : "§7Serveranzeige: §cAUS"
        );
    }
}

