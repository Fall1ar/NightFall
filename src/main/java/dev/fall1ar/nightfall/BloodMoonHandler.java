package dev.fall1ar.nightfall;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;

import java.util.List;

/**
 * Blood moon behaviour: a sound/particle cue at sunset and extra hostile spawns
 * around every overworld player for the whole night.
 */
public final class BloodMoonHandler {
    /** Tag put on mobs spawned while a blood moon is active. */
    public static final String BLOOD_MOON_TAG = "nightfall_blood_moon";

    private static final int SPAWN_INTERVAL_TICKS = 100;
    private static final int MIN_SPAWN_DISTANCE = 12;
    private static final int SPAWN_DISTANCE_SPREAD = 16;
    private static final int MAX_LIGHT_LEVEL = 7;
    private static final int NEARBY_SCAN_RADIUS = 48;
    private static final List<EntityType<? extends Mob>> SPAWN_TYPES = List.of(
            EntityTypes.ZOMBIE,
            EntityTypes.SKELETON,
            EntityTypes.SPIDER,
            EntityTypes.CREEPER
    );

    private BloodMoonHandler() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            NightfallConfig cfg = NightfallMod.config();
            if (!cfg.enabled || !cfg.bloodMoonEnabled || cfg.bloodMoonSpawnMultiplier <= 0.0) {
                return;
            }
            if (server.getTickCount() % SPAWN_INTERVAL_TICKS != 0) {
                return;
            }
            ServerLevel level = server.overworld();
            NightfallState state = NightfallState.get(server);
            long clock = level.getOverworldClockTime();
            if (!state.isBloodMoonActive() || !NightfallState.isNightTime(clock)) {
                return;
            }
            int night = state.currentNightNumber(clock);
            if (!DifficultyCurve.isBloodMoonNight(night, cfg)) {
                return;
            }
            for (ServerPlayer player : level.getPlayers(p -> true)) {
                int attempts = spawnAttempts(cfg, level.getRandom());
                for (int i = 0; i < attempts; i++) {
                    trySpawnNear(level, player, cfg);
                }
            }
        });
    }

    /** Number of extra spawn attempts for one interval (multiplier 2.0 = two attempts). */
    public static int spawnAttempts(NightfallConfig cfg, RandomSource random) {
        return DifficultyCurve.bloodMoonSpawnAttempts(cfg.bloodMoonSpawnMultiplier, random.nextDouble());
    }

    /** Cue played once when a blood moon begins. */
    public static void onStart(ServerLevel level, NightfallConfig cfg) {
        List<ServerPlayer> players = level.getPlayers(p -> true);
        for (ServerPlayer player : players) {
            if (cfg.soundsEnabled) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.0f, 0.8f);
            }
            if (cfg.particlesEnabled) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        24, 1.5, 1.0, 1.5, 0.02);
            }
        }
    }

    private static void trySpawnNear(ServerLevel level, ServerPlayer player, NightfallConfig cfg) {
        if (cfg.bloodMoonMobCap > 0) {
            int nearby = level.getEntitiesOfClass(Monster.class,
                    player.getBoundingBox().inflate(NEARBY_SCAN_RADIUS)).size();
            if (nearby >= cfg.bloodMoonMobCap) {
                return;
            }
        }
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 4; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = MIN_SPAWN_DISTANCE + random.nextDouble() * SPAWN_DISTANCE_SPREAD;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            int startY = (int) Math.floor(player.getY()) + random.nextInt(7) - 3;
            for (int offset = 0; offset <= 8; offset++) {
                BlockPos pos = new BlockPos(x, startY + offset, z);
                if (!isSpawnable(level, pos)) {
                    continue;
                }
                EntityType<? extends Mob> type = SPAWN_TYPES.get(random.nextInt(SPAWN_TYPES.size()));
                if (type.spawn(level, pos, EntitySpawnReason.EVENT) != null) {
                    return;
                }
            }
        }
    }

    private static boolean isSpawnable(ServerLevel level, BlockPos pos) {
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
