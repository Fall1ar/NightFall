package dev.fall1ar.nightfall;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import java.util.List;

/**
 * Blood moon behaviour: a sound/particle cue at sunset and extra hostile spawns
 * around every overworld player for the whole night.
 */
public final class BloodMoonHandler {
    /** Tag put on mobs spawned while a blood moon is active. */
    public static final String BLOOD_MOON_TAG = "nightfall_blood_moon";

    private static final int SPAWN_INTERVAL_TICKS = 100;
    private static final List<EntityType<? extends Mob>> SPAWN_TYPES = HostileSpawner.DEFAULT_TYPES;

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
                    HostileSpawner.trySpawnNear(level, player, cfg, SPAWN_TYPES);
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
}
