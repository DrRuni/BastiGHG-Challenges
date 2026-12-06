package runi.myddns.challenges.core.world;

import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.Set;

@SuppressWarnings("unused")
public class WorldProtectionManager implements Listener {

    private static final String CENTRAL_LOBBY =
            "world_challenges_lobby";

    private static final String MOBARMY_LOBBY =
            "world_mobarmy_lobby";

    private static final String MOBARMY_ARENA =
            "world_mobarmy_arena";

    private static final Set<String> PROTECTED_WORLDS =
            Set.of(
                    CENTRAL_LOBBY,
                    MOBARMY_LOBBY
            );

    public WorldProtectionManager() {}

    public void applyLoadedWorlds() {
        for (World world : Bukkit.getWorlds()) {
            if (isProtectedLobby(world)) {
                applyWorldSettings(world);
            } else if (world.getName().equalsIgnoreCase(MOBARMY_ARENA)) {
                applyArenaSettings(world);
            }
        }
    }

    private void applyArenaSettings(World world) {
        world.setGameRule(
                GameRules.MOB_GRIEFING,
                false
        );
    }

    private void applyWorldSettings(World world) {

        world.setGameRule(
                GameRules.SPAWN_MOBS,
                false
        );

        world.setGameRule(
                GameRules.MOB_GRIEFING,
                false
        );

        world.setGameRule(
                GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER,
                0
        );

        world.setGameRule(
                GameRules.ADVANCE_WEATHER,
                false
        );

        world.setStorm(false);
        world.setThundering(false);

        if (world.getName().equalsIgnoreCase(CENTRAL_LOBBY)) {

            world.setGameRule(
                    GameRules.ADVANCE_TIME,
                    false
            );

            world.setTime(18000);
        }
    }

    private boolean isProtectedLobby(World world) {

        if (world == null) {
            return false;
        }

        return PROTECTED_WORLDS.contains(
                world.getName().toLowerCase()
        );
    }

    private boolean isProtectedArena(World world) {
        return world != null
                && world.getName().equalsIgnoreCase(MOBARMY_ARENA);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();

        if (isProtectedLobby(world)) {
            applyWorldSettings(world);
        } else if (world.getName().equalsIgnoreCase(MOBARMY_ARENA)) {
            applyArenaSettings(world);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {

        if (isProtectedLobby(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {

        if (isProtectedLobby(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {

        if (isProtectedLobby(event.getPlayer().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent event) {

        if (isProtectedLobby(event.getPlayer().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {

        if (isProtectedLobby(event.getLocation().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onExplosion(EntityExplodeEvent event) {

        World world = event.getLocation().getWorld();

        if (isProtectedLobby(world) || isProtectedArena(world)) {
            event.blockList().clear();
        }
    }

    @EventHandler
    public void onBlockBurn(BlockBurnEvent event) {

        World world = event.getBlock().getWorld();

        if (isProtectedLobby(world) || isProtectedArena(world)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFireSpread(BlockSpreadEvent event) {

        World world = event.getBlock().getWorld();

        if (isProtectedLobby(world)
                || (isProtectedArena(world)
                && event.getSource().getType() == org.bukkit.Material.FIRE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onWeatherChange(WeatherChangeEvent event) {
        if (event.getWorld().getName().equalsIgnoreCase(CENTRAL_LOBBY)
                && event.toWeatherState()) {
            event.setCancelled(true);
        }
    }
}
