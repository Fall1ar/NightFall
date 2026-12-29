package dev.fall1ar.nightfall;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;

import java.util.List;

/**
 * Shared hostile spawning used by blood moons and by the {@code swarm} night
 * modifier: picks a dark, solid spot near a player and spawns a monster there.
 */
public final class HostileSpawner {
    /** Default blood moon spawn list. */
    public static final List<EntityType<? extends Mob>> DEFAULT_TYPES = List.of(
            EntityTypes.ZOMBIE,
            EntityTypes.SKELETON,
            EntityTypes.SPIDER,
            EntityTypes.CREEPER
    );

    private static final int MIN_SPAWN_DISTANCE = 12;
    private static final int SPAWN_DISTANCE_SPREAD = 16;
    private static final int MAX_LIGHT_LEVEL = 7;
    private static final int NEARBY_SCAN_RADIUS = 48;

    private HostileSpawner() {
    }

    /** Whether a mob spawned near {@code player} would exceed the configured nearby cap. */
    public static boolean isAtMobCap(ServerLevel level, ServerPlayer player, NightfallConfig cfg) {
        if (cfg.bloodMoonMobCap <= 0) {
            return false;
        }
        int nearby = level.getEntitiesOfClass(Monster.class,
                player.getBoundingBox().inflate(NEARBY_SCAN_RADIUS)).size();
        return nearby >= cfg.bloodMoonMobCap;
    }

    /**
     * Tries to spawn one monster from {@code types} around {@code player}.
     *
     * @return true when a mob was spawned
     */
    public static boolean trySpawnNear(ServerLevel level, ServerPlayer player, NightfallConfig cfg,
                                       List<EntityType<? extends Mob>> types) {
        if (types == null || types.isEmpty()) {
            return false;
        }
        if (isAtMobCap(level, player, cfg)) {
            return false;
        }
        BlockPos pos = findSpawnPos(level, player);
        if (pos == null) {
            return false;
        }
        EntityType<? extends Mob> type = types.get(level.getRandom().nextInt(types.size()));
        return type.spawn(level, pos, EntitySpawnReason.EVENT) != null;
    }

    /**
     * Finds a dark, solid spot near {@code player} suitable for a hostile mob.
     *
     * @return the position, or {@code null} when no spot was found
     */
    public static BlockPos findSpawnPos(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 4; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = MIN_SPAWN_DISTANCE + random.nextDouble() * SPAWN_DISTANCE_SPREAD;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            int startY = (int) Math.floor(player.getY()) + random.nextInt(7) - 3;
            for (int offset = 0; offset <= 8; offset++) {
                BlockPos pos = new BlockPos(x, startY + offset, z);
                if (isSpawnable(level, pos)) {
                    return pos;
                }
            }
        }
        return null;
    }

    public static boolean isSpawnable(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) {
            return false;
        }
        if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
            return false;
        }
        if (!level.getBlockState(pos.below()).isSolidRender()) {
            return false;
        }
        return level.getMaxLocalRawBrightness(pos) <= MAX_LIGHT_LEVEL;
    }
}
