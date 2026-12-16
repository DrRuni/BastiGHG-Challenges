
package runi.myddns.challenges.games.chunkrandomizer.managers;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.persistence.PersistentDataType;
import runi.myddns.challenges.ChallengeMain;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.DifficultyManager;
import runi.myddns.challenges.games.chunkrandomizer.difficulty.MobCategories;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class MobManager implements Listener {

    private final ChallengeMain plugin;
    private final StartManager startManager;
    private final DataManager dataManager;
    private final DifficultyManager difficultyManager;
    private final Runnable onMobDefeated;
    private final NamespacedKey mobKey;

    private UUID activeMobId;

    public MobManager(
            ChallengeMain plugin,
            StartManager startManager,
            DataManager dataManager,
            DifficultyManager difficultyManager,
            Runnable onMobDefeated
    ) {
        this.plugin = plugin;
        this.startManager = startManager;
        this.dataManager = dataManager;
        this.difficultyManager = difficultyManager;
        this.onMobDefeated = onMobDefeated;
        this.mobKey = new NamespacedKey(plugin, "chunkrandomizer_mob");
    }

    public Location prepareSpawnLocation(Location location) {

        if (location == null || location.getWorld() == null) {
            return null;
        }

        World world = location.getWorld();

        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;

        // Wurde der Chunk bereits randomisiert?
        boolean alreadyProcessed = dataManager.isChunkProcessed(
                world,
                chunkX,
                chunkZ
        );

        return findSpawnLocation(
                world,
                chunkX,
                chunkZ,
                location.getBlockY(),
                !alreadyProcessed
        );
    }

    public boolean spawnMob(
            Location chunkLocation,
            Location preparedLocation
    ) {

        if (!startManager.isStarted()) return false;
        if (chunkLocation == null || chunkLocation.getWorld() == null) {
            return false;
        }

        if (dataManager.getData() == null) return false;
        if (dataManager.getData().getBoolean("mob.active", false)) {
            return false;
        }

        EntityType type = difficultyManager.selectRandomMob();

        if (type == null) {

            plugin.getLogger().warning(
                    "ChunkRandomizer: Kein zulässiger Challenge-Mob verfügbar!"
            );

            return false;
        }

        return spawnInChunk(chunkLocation, type, preparedLocation);
    }

    // ============================================================
    // SPAWN IM CHUNK
    // ============================================================

    private boolean spawnInChunk(
            Location chunkLocation,
            EntityType type
    ) {
        return spawnInChunk(chunkLocation, type, null);
    }

    private boolean spawnInChunk(
            Location chunkLocation,
            EntityType type,
            Location preparedLocation
    ) {

        World world = chunkLocation.getWorld();
        if (world == null) return false;

        int chunkX = chunkLocation.getBlockX() >> 4;
        int chunkZ = chunkLocation.getBlockZ() >> 4;

        Location spawnLocation = preparedLocation != null
                ? preparedLocation.clone()
                : null;

        if (spawnLocation != null) {
            if (!world.equals(spawnLocation.getWorld())
                    || (spawnLocation.getBlockX() >> 4) != chunkX
                    || (spawnLocation.getBlockZ() >> 4) != chunkZ
                    || !isValidSpawnLocation(spawnLocation, false)) {
                spawnLocation = null;
            }
        }

        if (spawnLocation == null) {
            spawnLocation = findSpawnLocation(
                    world, chunkX, chunkZ,
                    chunkLocation.getBlockY(), false
            );
        }

        if (spawnLocation == null) {
            spawnLocation = createEmergencyMobSpawn(
                    world, chunkX, chunkZ, chunkLocation.getBlockY()
            );
        }

        if (spawnLocation == null) {
            plugin.getLogger().warning(
                    "ChunkRandomizer: Kein geeigneter Mob-Spawn gefunden."
            );
            return false;
        }

        spawnLocation = adjustFlyingMobSpawn(spawnLocation, type);
        Entity entity = world.spawnEntity(spawnLocation, type);

        if (!(entity instanceof LivingEntity mob)) {
            entity.remove();
            return false;
        }

        // Dauerhaft als Challenge-Mob kennzeichnen
        mob.getPersistentDataContainer().set(
                mobKey,
                PersistentDataType.BYTE,
                (byte) 1
        );

        mob.setPersistent(true);

        if (mob instanceof Mob challengeMob) {
            challengeMob.setPersistenceRequired(true);
        }

        activeMobId = mob.getUniqueId();

        FileConfiguration data = dataManager.getData();

        data.set("mob.active", true);
        data.set("mob.uuid", activeMobId.toString());
        data.set("mob.type", type.name());

        dataManager.save();

        Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> {
                    if (Bukkit.getWorld(world.getUID()) != null) {
                        world.save(true);
                    }
                },
                40L
        );

        plugin.getLogger().info(
                "ChunkRandomizer: Challenge-Mob gespawnt: " + type
        );

        return true;
    }

    // ============================================================
    // SICHERE OBERFLÄCHE FINDEN
    // ============================================================


    private Location findSpawnLocation(
            World world,
            int chunkX,
            int chunkZ,
            int preferredY,
            boolean excludeTrees
    ) {

        ThreadLocalRandom random = ThreadLocalRandom.current();

        // Zufälliger Startpunkt, aber jede Position genau einmal prüfen
        int start = random.nextInt(196);

        for (int attempt = 0; attempt < 196; attempt++) {

            int index = (start + attempt) % 196;

            int x = chunkX * 16 + 1 + index % 14;
            int z = chunkZ * 16 + 1 + index / 14;

            Location location;

            if (world.getEnvironment() == World.Environment.NETHER) {

                location = findNetherSpawn(
                        world, x, z, preferredY, excludeTrees
                );

            } else {

                location = findSurfaceSpawn(
                        world, x, z, excludeTrees
                );
            }

            if (location != null) {
                return location;
            }
        }

        return null;
    }

    private Location findSurfaceSpawn(
            World world,
            int x,
            int z,
            boolean excludeTrees
    ) {

        int y = world.getHighestBlockYAt(
                x, z, HeightMap.WORLD_SURFACE
        );

        if (y < world.getMinHeight()
                || y + 3 >= world.getMaxHeight()) {
            return null;
        }

        Block ground = world.getBlockAt(x, y, z);

        if (!isValidSpawnGround(ground, excludeTrees)) {
            return null;
        }

        Location spawn = new Location(
                world,
                x + 0.5,
                y + 1.0,
                z + 0.5
        );

        if (!hasSpawnSpace(spawn)) {
            return null;
        }

        return spawn;
    }

    private Location findNetherSpawn(
            World world, int x, int z, int preferredY, boolean excludeTrees
    ) {
        int minY = world.getMinHeight() + 1;
        int maxY = Math.min(123, world.getMaxHeight() - 3);
        int startY = Math.clamp(preferredY, minY, maxY);
        int maxOffset = Math.max(startY - minY, maxY - startY);

        for (int offset = 0; offset <= maxOffset; offset++) {
            int upperY = startY + offset;
            if (upperY <= maxY) {
                Location spawn = new Location(world, x + 0.5, upperY, z + 0.5);
                if (isValidSpawnLocation(spawn, excludeTrees)) return spawn;
            }
            int lowerY = startY - offset;
            if (offset > 0 && lowerY >= minY) {
                Location spawn = new Location(world, x + 0.5, lowerY, z + 0.5);
                if (isValidSpawnLocation(spawn, excludeTrees)) return spawn;
            }
        }
        return null;
    }

    private boolean isValidSpawnGround(Block ground, boolean excludeTrees) {
        Material type = ground.getType();
        if (!type.isSolid() || ground.isPassable()) return false;

        if (excludeTrees && (org.bukkit.Tag.LOGS.isTagged(type)
                || org.bukkit.Tag.LEAVES.isTagged(type))) return false;

        return switch (type) {
            case BEDROCK, MAGMA_BLOCK, CACTUS, CAMPFIRE,
                 SOUL_CAMPFIRE, POWDER_SNOW -> false;
            default -> true;
        };
    }

    private boolean hasSpawnSpace(Location location) {
        World world = location.getWorld();
        if (world == null) return false;
        int y = location.getBlockY();
        if (y < world.getMinHeight() + 1 || y + 2 >= world.getMaxHeight()) return false;
        if (world.getEnvironment() == World.Environment.NETHER && y > 123) return false;

        Block feet = location.getBlock();
        for (int i = 0; i < 3; i++) {
            if (!feet.getRelative(0, i, 0).getType().isAir()) return false;
        }
        return true;
    }

    private boolean isValidSpawnLocation(Location location, boolean excludeTrees) {
        if (!hasSpawnSpace(location)) return false;
        return isValidSpawnGround(location.getBlock().getRelative(0, -1, 0), excludeTrees);
    }

    private Location createEmergencyMobSpawn(
            World world, int chunkX, int chunkZ, int preferredY
    ) {
        int minY = world.getMinHeight() + 1;
        int maxY = world.getMaxHeight() - 3;
        if (world.getEnvironment() == World.Environment.NETHER) {
            maxY = Math.min(maxY, 123);
        }
        int y = Math.clamp(preferredY, minY, maxY);

        for (int dx = 1; dx <= 14; dx++) {
            for (int dz = 1; dz <= 14; dz++) {
                int x = chunkX * 16 + dx;
                int z = chunkZ * 16 + dz;
                Block ground = world.getBlockAt(x, y - 1, z);
                Block feet = world.getBlockAt(x, y, z);
                Block head = world.getBlockAt(x, y + 1, z);
                Block above = world.getBlockAt(x, y + 2, z);

                if (isProtectedSpawnBlock(ground) || isProtectedSpawnBlock(feet)
                        || isProtectedSpawnBlock(head) || isProtectedSpawnBlock(above)) continue;

                if (!isValidSpawnGround(ground, false)) {
                    ground.setType(Material.STONE, false);
                }
                feet.setType(Material.AIR, false);
                head.setType(Material.AIR, false);
                above.setType(Material.AIR, false);
                plugin.getLogger().warning("ChunkRandomizer: Notfall-Mob-Spawn erstellt.");
                return new Location(world, x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }

    private boolean isProtectedSpawnBlock(Block block) {
        return switch (block.getType()) {
            case BEDROCK, OBSIDIAN, NETHER_PORTAL, END_PORTAL,
                 END_PORTAL_FRAME, END_GATEWAY -> true;
            default -> false;
        };
    }

    // ============================================================
    // MOB-TOD
    // ============================================================

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {

        completeChallengeMob(event.getEntity());
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onMobExplode(EntityExplodeEvent event) {

        if (event.getEntityType() != EntityType.CREEPER) return;

        if (event.getEntity() instanceof LivingEntity mob) {

            completeChallengeMob(mob);
        }
    }

    private void completeChallengeMob(LivingEntity mob) {

        if (!startManager.isStarted()) return;
        if (activeMobId == null) return;

        if (!mob.getUniqueId().equals(activeMobId)) return;
        if (!isChallengeMob(mob)) return;

        FileConfiguration data = dataManager.getData();

        if (data == null) return;

        activeMobId = null;

        data.set("mob.active", false);
        data.set("mob.uuid", "");
        data.set("mob.type", "");

        // Fortschritt der Challenge erhöhen
        dataManager.incrementCompletedMobs();

        plugin.getLogger().info(
                "ChunkRandomizer: Challenge-Mob erledigt."
        );

        // WorldBorder freigeben
        onMobDefeated.run();
    }

    // ============================================================
    // WIEDERHERSTELLUNG
    // ============================================================

    public boolean restoreMob() {

        if (!startManager.isStarted()) return false;

        FileConfiguration data = dataManager.getData();

        if (data == null
                || !data.getBoolean("mob.active", false)) {
            return false;
        }

        String worldName = data.getString("border.world", "");
        World world = Bukkit.getWorld(worldName);

        if (world == null) return false;

        String uuidText = data.getString("mob.uuid", "");

        UUID savedId = null;

        try {
            if (!uuidText.isBlank()) {
                savedId = UUID.fromString(uuidText);
            }
        } catch (IllegalArgumentException ignored) {
            // Ungültige UUID: Mob im gespeicherten Chunk suchen.
        }

        double centerX = data.getDouble("border.center.x");
        double centerZ = data.getDouble("border.center.z");

        int chunkX = Math.floorDiv((int) Math.floor(centerX), 16);
        int chunkZ = Math.floorDiv((int) Math.floor(centerZ), 16);

        Chunk chunk = world.getChunkAt(chunkX, chunkZ);

        // Vorhandenes Mob im Chunk suchen
        for (Entity entity : chunk.getEntities()) {

            if (!(entity instanceof LivingEntity mob)) continue;
            if (!isChallengeMob(mob)) continue;

            if (savedId != null
                    && !mob.getUniqueId().equals(savedId)) {
                continue;
            }

            activeMobId = mob.getUniqueId();

            data.set("mob.uuid", activeMobId.toString());
            dataManager.save();

            return true;
        }

        // Gespeichertes Mob fehlt: Ersatz erzeugen
        String typeName = data.getString("mob.type", "");

        EntityType type;

        try {
            type = EntityType.valueOf(typeName);
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning(
                    "ChunkRandomizer: Ungültiger Mob-Typ: " + typeName
            );
            return false;
        }

        // Nur gültige Challenge-Mobs wiederherstellen
        if (!MobCategories.isValidMob(type)) {
            return false;
        }

        // Fehlendes Mob durch dieselbe Tierart ersetzen
        data.set("mob.active", false);

        double centerY = data.getDouble("border.center.y", 64.0);

        return spawnInChunk(
                new Location(world, centerX, centerY, centerZ),
                type
        );
    }

    // ============================================================
// HELFER
// ============================================================

    private int getFlyingMobSpawnOffset(EntityType type) {

        return switch (type) {

            case BAT,
                 BEE,
                 ALLAY,
                 VEX,
                 BLAZE -> 6;

            case PHANTOM -> 8;

            case GHAST,
                 HAPPY_GHAST -> 10;

            case ENDER_DRAGON -> 15;

            default -> 0;
        };
    }

    private Location adjustFlyingMobSpawn(
            Location location,
            EntityType type
    ) {

        int offset = getFlyingMobSpawnOffset(type);

        if (offset == 0) return location;

        // Gewünschte Höhe prüfen und bei Bedarf reduzieren
        for (int height = offset; height > 0; height--) {

            Location candidate = location.clone()
                    .add(0, height, 0);

            if (hasSpawnSpace(candidate)) {
                return candidate;
            }
        }

        // Ursprüngliche Position verwenden
        return location;
    }

    private boolean isChallengeMob(LivingEntity mob) {

        Byte marker = mob.getPersistentDataContainer().get(
                mobKey,
                PersistentDataType.BYTE
        );

        return marker != null && marker == (byte) 1;
    }

    // ============================================================
    // ENTLADEN
    // ============================================================

    public void shutdown() {

        activeMobId = null;
    }

    public void reset() {

        if (activeMobId != null) {

            Entity entity = Bukkit.getEntity(activeMobId);

            if (isChallengeMobEntity(entity)) {
                entity.remove();
            }
        }

        activeMobId = null;
    }

    private boolean isChallengeMobEntity(Entity entity) {

        if (!(entity instanceof LivingEntity mob)) {
            return false;
        }

        return isChallengeMob(mob);
    }
}
