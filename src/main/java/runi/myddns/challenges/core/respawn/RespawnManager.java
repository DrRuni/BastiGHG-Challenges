package runi.myddns.challenges.core.respawn;

import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.core.world.GameWorldDefinition;
import runi.myddns.challenges.games.chunkrandomizer.ChunkRandomizerGame;

public final class RespawnManager implements Listener {

    private final ChallengeMain plugin;

    public RespawnManager(ChallengeMain plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {

        if (event.getRespawnReason()
                == PlayerRespawnEvent.RespawnReason.END_PORTAL) {
            return;
        }

        GameRespawnDefinition definition =
                getDefinition(event.getPlayer().getWorld());

        if (definition == null) return;

        Location respawn = switch (definition.respawnMode()) {

            case CUSTOM -> {

                var game = plugin.getGameManager()
                        .getGame(definition.gameId());

                yield game instanceof GameRespawnDefinition.CustomSource source
                        && game.isLoaded()
                        ? source.resolveRespawn(event)
                        : null;
            }

            case BORDER_CENTER, START_LOCATION ->
                    borderRespawn(event, definition);

            case WORLD_SPAWN ->
                    getWorldSpawn(definition);

            case LAST_ACTIVE_CHUNK ->
                    getLastActiveChunkRespawn(definition);
        };

        if (respawn != null) {
            event.setRespawnLocation(respawn);
        }
    }

    private GameRespawnDefinition.BorderSource activeBorder(
            GameRespawnDefinition definition
    ) {

        var game = plugin.getGameManager()
                .getGame(definition.gameId());

        return game instanceof GameRespawnDefinition.BorderSource source
                && source.isBorderActive()
                ? source
                : null;
    }

    private NamespacedKey revisionKey(
            GameRespawnDefinition definition
    ) {

        return new NamespacedKey(
                plugin,
                "respawn_revision_" + definition.gameId()
        );
    }

    private boolean current(
            Player player,
            GameRespawnDefinition definition,
            GameRespawnDefinition.BorderSource source
    ) {

        String revision = source.respawnRevision();

        return revision == null
                || revision.equals(
                player.getPersistentDataContainer().get(
                        revisionKey(definition),
                        PersistentDataType.STRING
                )
        );
    }

    private static boolean belongsTo(
            Location target,
            String gameId
    ) {

        if (target == null || target.getWorld() == null) {
            return false;
        }

        String name = target.getWorld().getName();

        return GameWorldDefinition.ALL.stream()
                .anyMatch(world ->
                        world.gameId().equals(gameId)
                                && world.worldName().equalsIgnoreCase(name)
                );
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onPlayerSetSpawn(PlayerSetSpawnEvent event) {

        Location location = event.getLocation();

        if (location == null) return;

        GameRespawnDefinition definition =
                getDefinition(location.getWorld());

        if (definition == null) return;

        if (definition.usesRevision()
                && activeBorder(definition) == null) {

            return;
        }

        switch (event.getCause()) {

            case BED -> {

                if (!definition.allowBedRespawn()) {
                    event.setCancelled(true);
                }
            }

            case RESPAWN_ANCHOR -> {

                if (!definition.allowAnchorRespawn()) {
                    event.setCancelled(true);
                }
            }

            default -> {
            }
        }
    }

    private GameRespawnDefinition getDefinition(World world) {

        if (world == null) return null;

        for (GameWorldDefinition worldDefinition
                : GameWorldDefinition.ALL) {

            if (worldDefinition.worldName()
                    .equalsIgnoreCase(world.getName())) {

                return GameRespawnDefinition.getDefinition(
                        worldDefinition.gameId()
                );
            }
        }

        return null;
    }

    private Location getWorldSpawn(
            GameRespawnDefinition definition
    ) {

        World world = Bukkit.getWorld(
                definition.fallbackWorld().worldName()
        );

        return world == null
                ? null
                : world.getSpawnLocation();
    }

    private Location getLastActiveChunkRespawn(
            GameRespawnDefinition definition
    ) {

        var game = plugin.getGameManager()
                .getGame(definition.gameId());

        if (!(game instanceof ChunkRandomizerGame cr)) {
            return getWorldSpawn(definition);
        }

        if (!cr.isLoaded()) {
            return getWorldSpawn(definition);
        }

        var dataManager = cr.getDataManager();
        var data = dataManager.getData();

        if (data == null || !dataManager.isStarted()) {
            return getWorldSpawn(definition);
        }

        String worldName = data.getString("border.world");

        double centerX = data.getDouble("border.center.x");
        double centerZ = data.getDouble("border.center.z");
        double centerY = data.getDouble(
                "border.center.y",
                Double.NaN
        );

        if (worldName == null
                || !data.contains("border.center.x")
                || !data.contains("border.center.z")) {

            return getWorldSpawn(definition);
        }

        World world = Bukkit.getWorld(worldName);

        if (world == null
                || !plugin.getGameWorldManager().isGameWorld(
                world,
                definition.gameId()
        )) {

            return getWorldSpawn(definition);
        }

        int chunkX = Math.floorDiv(
                (int) Math.floor(centerX), 16
        );

        int chunkZ = Math.floorDiv(
                (int) Math.floor(centerZ), 16
        );

        if (definition.findSafeLocation()) {

            Location safeLocation = findSafeLocation(
                    world,
                    chunkX,
                    chunkZ,
                    centerY
            );

            if (safeLocation != null) {
                return safeLocation;
            }

            return createEmergencySpawn(
                    world,
                    chunkX,
                    chunkZ
            );
        }

        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;

        return new Location(
                world,
                x + 0.5,
                world.getHighestBlockYAt(x, z) + 1,
                z + 0.5
        );
    }

    private Location findSafeLocation(
            World world,
            int chunkX,
            int chunkZ
    ) {

        int centerX = chunkX * 16 + 8;
        int centerZ = chunkZ * 16 + 8;

        int minX = chunkX * 16;
        int minZ = chunkZ * 16;

        for (int radius = 0; radius <= 8; radius++) {

            for (int dx = -radius; dx <= radius; dx++) {

                for (int dz = -radius; dz <= radius; dz++) {

                    if (Math.max(Math.abs(dx), Math.abs(dz))
                            != radius) {
                        continue;
                    }

                    int x = centerX + dx;
                    int z = centerZ + dz;

                    if (x < minX || x > minX + 15
                            || z < minZ || z > minZ + 15) {
                        continue;
                    }

                    Location location = findSafeColumn(
                            world,
                            x,
                            z
                    );

                    if (location != null) {
                        return location;
                    }
                }
            }
        }

        return null;
    }

    private Location borderRespawn(
            PlayerRespawnEvent event,
            GameRespawnDefinition definition
    ) {

        GameRespawnDefinition.BorderSource source =
                activeBorder(definition);

        // Event nicht gestartet -> Vanilla
        if (source == null) return null;

        Location target = event.getRespawnLocation();

        // Persönlichen Respawnpunkt überprüfen
        if (current(event.getPlayer(), definition, source)) {

            boolean ownWorld =
                    belongsTo(target, definition.gameId());

            // Gültiger Respawnanker
            if (event.isAnchorSpawn()
                    && definition.allowAnchorRespawn()
                    && ownWorld
                    && target.getWorld().getEnvironment()
                    == World.Environment.NETHER) {

                return null;
            }

            // Individuelle Bett-Respawn-Logik
            if (definition.allowBedRespawn()
                    && !event.isAnchorSpawn()) {

                Location bed = source.bedSpawn(event);

                if (belongsTo(bed, definition.gameId())
                        && bed.getWorld().getEnvironment()
                        == World.Environment.NORMAL) {

                    return bed;
                }
            }
        }

        // Kein gültiger persönlicher Respawnpunkt
        Location center = source.borderCenter();

        if (center == null || center.getWorld() == null) {
            return getWorldSpawn(definition);
        }

        // LevelBlock: gespeicherte Startposition inklusive Y
        if (definition.respawnMode()
                == GameRespawnDefinition.RespawnMode.START_LOCATION) {

            return center.clone();
        }

        World world = center.getWorld();

        return new Location(
                world,
                center.getX(),
                world.getHighestBlockYAt(center) + 1,
                center.getZ()
        );
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void rememberSpawn(PlayerSetSpawnEvent event) {

        Location target = event.getLocation();

        if (target == null) return;

        GameRespawnDefinition definition =
                getDefinition(target.getWorld());

        if (definition == null || !definition.usesRevision()) {
            return;
        }

        boolean allowed = switch (event.getCause()) {

            case BED -> definition.allowBedRespawn();

            case RESPAWN_ANCHOR ->
                    definition.allowAnchorRespawn();

            default -> false;
        };

        if (!allowed) return;

        GameRespawnDefinition.BorderSource source = activeBorder(definition);

        if (source == null || source.respawnRevision() == null) {
            return;
        }

        event.getPlayer().getPersistentDataContainer().set(
                revisionKey(definition),
                PersistentDataType.STRING,
                source.respawnRevision()
        );
    }

    public static void invalidateSpawns(String gameId) {

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (belongsTo(player.getRespawnLocation(), gameId)) {

                player.setRespawnLocation(null, true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {

        clearStaleSpawn(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onWorldChange(PlayerChangedWorldEvent event) {

        clearStaleSpawn(event.getPlayer());
    }

    private void clearStaleSpawn(Player player) {

        Location target = player.getRespawnLocation();

        if (target == null) return;

        GameRespawnDefinition definition =
                getDefinition(target.getWorld());

        if (definition == null || !definition.usesRevision()) {
            return;
        }

        GameRespawnDefinition.BorderSource source = activeBorder(definition);

        if (source != null
                && !current(player, definition, source)) {

            player.setRespawnLocation(null, true);
        }
    }

    public static void ensureRegistered(ChallengeMain plugin) {

        for (var registered :
                PlayerRespawnEvent.getHandlerList()
                        .getRegisteredListeners()) {

            if (registered.getPlugin() == plugin
                    && registered.getListener()
                    instanceof RespawnManager) {

                return;
            }
        }

        Bukkit.getPluginManager().registerEvents(
                new RespawnManager(plugin),
                plugin
        );
    }

    private Location findSafeLocation(
            World world,
            int chunkX,
            int chunkZ,
            double preferredY
    ) {

        if (!Double.isFinite(preferredY)) {
            return findSafeLocation(world, chunkX, chunkZ);
        }

        int minY = world.getMinHeight() + 1;
        int maxY = world.getMaxHeight() - 2;

        if (world.getEnvironment() == World.Environment.NETHER) {
            maxY = Math.min(maxY, 124);
        }

        int startY = Math.clamp(
                (int) Math.floor(preferredY),
                minY,
                maxY
        );

        int maxOffset = Math.max(
                startY - minY,
                maxY - startY
        );

        for (int offset = 0; offset <= maxOffset; offset++) {

            int upperY = startY + offset;

            if (upperY <= maxY) {

                Location location = findSafeAtHeight(
                        world, chunkX, chunkZ, upperY
                );

                if (location != null) return location;
            }

            int lowerY = startY - offset;

            if (offset > 0 && lowerY >= minY) {

                Location location = findSafeAtHeight(
                        world, chunkX, chunkZ, lowerY
                );

                if (location != null) return location;
            }
        }

        return null;
    }

    private Location findSafeAtHeight(
            World world,
            int chunkX,
            int chunkZ,
            int y
    ) {

        int minX = chunkX * 16;
        int minZ = chunkZ * 16;

        int centerX = minX + 8;
        int centerZ = minZ + 8;

        // Von der Chunk-Mitte nach außen suchen
        for (int radius = 0; radius <= 8; radius++) {

            for (int dx = -radius; dx <= radius; dx++) {

                for (int dz = -radius; dz <= radius; dz++) {

                    if (Math.max(Math.abs(dx), Math.abs(dz))
                            != radius) {
                        continue;
                    }

                    int x = centerX + dx;
                    int z = centerZ + dz;

                    // Innerhalb des Chunks bleiben
                    if (x < minX || x > minX + 15
                            || z < minZ || z > minZ + 15) {
                        continue;
                    }

                    Block ground = world.getBlockAt(x, y - 1, z);
                    Block feet = world.getBlockAt(x, y, z);
                    Block head = world.getBlockAt(x, y + 1, z);

                    if (!isSafeGround(ground)) continue;
                    if (!feet.getType().isAir()) continue;
                    if (!head.getType().isAir()) continue;

                    return new Location(
                            world,
                            x + 0.5,
                            y,
                            z + 0.5
                    );
                }
            }
        }

        return null;
    }

    private Location findSafeColumn(
            World world,
            int x,
            int z
    ) {

        int highestY;

        if (world.getEnvironment() == World.Environment.NETHER) {

            // Unterhalb des Netherdachs bleiben
            highestY = Math.min(
                    123,
                    world.getMaxHeight() - 3
            );

        } else {

            highestY = Math.min(
                    world.getHighestBlockYAt(
                            x, z, HeightMap.WORLD_SURFACE
                    ),
                    world.getMaxHeight() - 3
            );
        }

        for (int y = highestY;
             y >= world.getMinHeight();
             y--) {

            Block ground = world.getBlockAt(x, y, z);
            Block feet = ground.getRelative(0, 1, 0);
            Block head = ground.getRelative(0, 2, 0);

            if (!isSafeGround(ground)) continue;

            if (!feet.getType().isAir()) continue;
            if (!head.getType().isAir()) continue;

            return new Location(
                    world,
                    x + 0.5,
                    y + 1.0,
                    z + 0.5
            );
        }

        return null;
    }

    private boolean isSafeGround(Block block) {

        Material material = block.getType();

        if (!material.isSolid() || block.isPassable()) {
            return false;
        }

        return switch (material) {

            case MAGMA_BLOCK,
                 CACTUS,
                 CAMPFIRE,
                 SOUL_CAMPFIRE,
                 POWDER_SNOW,
                 BEDROCK -> false;

            default -> true;
        };
    }

    private Location createEmergencySpawn(
            World world,
            int chunkX,
            int chunkZ
    ) {

        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;

        int y = world.getEnvironment()
                == World.Environment.NETHER
                ? 64
                : Math.max(
                64,
                world.getHighestBlockYAt(x, z) + 1
        );

        y = Math.clamp(
                y,
                world.getMinHeight() + 1,
                world.getMaxHeight() - 3
        );

        world.getBlockAt(x, y - 1, z)
                .setType(Material.STONE, false);

        world.getBlockAt(x, y, z)
                .setType(Material.AIR, false);

        world.getBlockAt(x, y + 1, z)
                .setType(Material.AIR, false);

        plugin.getLogger().warning("RespawnManager: Fallback spawn created in " + world.getName()
                + " | Chunk: " + chunkX + ", " + chunkZ);

        return new Location(
                world,
                x + 0.5,
                y,
                z + 0.5
        );
    }
}
