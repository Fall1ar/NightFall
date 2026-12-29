package dev.fall1ar.nightfall;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Blood moon behaviour: a sound/particle cue at sunset and extra hostile spawns
 * around every overworld player for the whole night.
 */
public final class BloodMoonHandler {
    /** Tag put on mobs spawned while a blood moon is active. */
    public static final String BLOOD_MOON_TAG = "nightfall_blood_moon";

    private static final int SPAWN_INTERVAL_TICKS = 100;

    /** Default {@code bloodMoonMobs} list (entity ids). */
    public static final List<String> DEFAULT_SPAWN_IDS = List.of(
            "minecraft:zombie",
            "minecraft:skeleton",
            "minecraft:spider",
            "minecraft:creeper"
    );

    /** Bosses that are never picked for blood moon spawns. */
    private static final List<String> ALWAYS_EXCLUDED_IDS = List.of(
            "minecraft:ender_dragon",
            "minecraft:wither"
    );

    private BloodMoonHandler() {
    }

    /**
     * Cleans a configured mob list: trims, lowercases, drops blanks and
     * duplicates, and falls back to the default list when nothing is left.
     */
    public static List<String> normalizeSpawnList(List<String> ids) {
        LinkedHashSet<String> cleaned = new LinkedHashSet<>();
        if (ids != null) {
            for (String id : ids) {
                if (id == null) {
                    continue;
                }
                String normalized = id.trim().toLowerCase(Locale.ROOT);
                if (!normalized.isEmpty()) {
                    cleaned.add(normalized);
                }
            }
        }
        if (cleaned.isEmpty()) {
            return new ArrayList<>(DEFAULT_SPAWN_IDS);
        }
        return new ArrayList<>(cleaned);
    }

    /** Whether an entity id is blocked for blood moons by the config. */
    public static boolean isExcludedId(String entityId, NightfallConfig cfg) {
        String normalized = entityId == null ? "" : entityId.trim().toLowerCase(Locale.ROOT);
        if (ALWAYS_EXCLUDED_IDS.contains(normalized)) {
            return true;
        }
        return Exclusions.isExcludedId(normalized, cfg.excludedEntities);
    }

    /**
     * Entity ids a blood moon may actually spawn: the normalized
     * {@code bloodMoonMobs} list minus excluded ids. If everything is excluded
     * it falls back to the non-excluded defaults.
     */
    public static List<String> effectiveSpawnIds(NightfallConfig cfg) {
        List<String> allowed = new ArrayList<>();
        for (String id : normalizeSpawnList(cfg.bloodMoonMobs)) {
            if (!isExcludedId(id, cfg)) {
                allowed.add(id);
            }
        }
        if (allowed.isEmpty()) {
            for (String id : DEFAULT_SPAWN_IDS) {
                if (!isExcludedId(id, cfg)) {
                    allowed.add(id);
                }
            }
        }
        return allowed;
    }

    /**
     * Resolves the effective ids against the entity type registry. Unknown ids
     * and types that are not mobs are skipped.
     */
    public static List<EntityType<? extends Mob>> resolveSpawnTypes(NightfallConfig cfg) {
        List<EntityType<? extends Mob>> types = new ArrayList<>();
        for (String id : effectiveSpawnIds(cfg)) {
            Identifier key = Identifier.tryParse(id);
            if (key == null) {
                continue;
            }
            BuiltInRegistries.ENTITY_TYPE.getOptional(key).ifPresent(type -> {
                if (Mob.class.isAssignableFrom(type.getBaseClass())) {
                    @SuppressWarnings("unchecked")
                    EntityType<? extends Mob> mobType = (EntityType<? extends Mob>) type;
                    types.add(mobType);
                }
            });
        }
        return types;
    }

    /** Whether blood moons apply to a dimension id (overworld only). */
    public static boolean appliesToId(String dimensionId) {
        return "minecraft:overworld".equals(dimensionId);
    }

    /** Whether blood moons apply to a dimension (overworld only). */
    public static boolean appliesTo(ResourceKey<Level> dimension) {
        return dimension != null && appliesToId(dimension.identifier().toString());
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
            if (!appliesTo(level.dimension())) {
                return;
            }
            NightfallState state = NightfallState.get(server);
            long clock = level.getOverworldClockTime();
            if (!state.isBloodMoonActive() || !NightfallState.isNightTime(clock)) {
                return;
            }
            int night = state.currentNightNumber(clock);
            if (!DifficultyCurve.isBloodMoonNight(night, cfg)) {
                return;
            }
            List<EntityType<? extends Mob>> spawnTypes = resolveSpawnTypes(cfg);
            if (spawnTypes.isEmpty()) {
                return;
            }
            for (ServerPlayer player : level.getPlayers(p -> true)) {
                int attempts = spawnAttempts(cfg, level.getRandom());
                for (int i = 0; i < attempts; i++) {
                    HostileSpawner.trySpawnNear(level, player, cfg, spawnTypes);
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
        if (!appliesTo(level.dimension())) {
            return;
        }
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
