package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Runtime effects of night modifiers that are not tied to a single mob spawn:
 * the {@code swarm} extra spawns, the {@code darkness} spawn-light override and
 * syncing the visual fog/darkness state to clients that have the mod installed.
 */
public final class ModifierEffects {
    private static final int SWARM_INTERVAL_TICKS = 100;
    private static final int SYNC_INTERVAL_TICKS = 20;
    private static final Map<UUID, String> SENT = new HashMap<>();

    private ModifierEffects() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % SWARM_INTERVAL_TICKS == 0) {
                swarmTick(server);
            }
            if (server.getTickCount() % SYNC_INTERVAL_TICKS == 0) {
                syncVisuals(server);
            }
        });
    }

    /** Extra hostile spawn attempts during a {@code swarm} night, every 5 seconds. */
    private static void swarmTick(MinecraftServer server) {
        NightfallConfig cfg = NightfallMod.config();
        if (!cfg.enabled || !cfg.modifiersEnabled || cfg.swarmSpawnMultiplier <= 0.0) {
            return;
        }
        ServerLevel level = server.overworld();
        NightfallState state = NightfallState.get(server);
        long clock = level.getOverworldClockTime();
        if (!NightfallState.isNightTime(clock)) {
            return;
        }
        int night = state.currentNightNumber(clock);
        if (NightModifier.forNightOrNull(night, cfg) != NightModifier.SWARM) {
            return;
        }
        int attempts = DifficultyCurve.bloodMoonSpawnAttempts(cfg.swarmSpawnMultiplier, level.getRandom().nextDouble());
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            for (int i = 0; i < attempts; i++) {
                HostileSpawner.trySpawnNear(level, player, cfg, HostileSpawner.DEFAULT_TYPES);
            }
        }
    }

    /**
     * Whether the current night ignores natural sky light for monster spawning.
     * Used by the {@code darkness} modifier through a small mixin.
     */
    public static boolean isDarknessNight(ServerLevelAccessor accessor) {
        NightfallConfig cfg = NightfallMod.config();
        if (!cfg.enabled || !cfg.modifiersEnabled) {
            return false;
        }
        ServerLevel level = accessor.getLevel();
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        long clock = level.getOverworldClockTime();
        if (!NightfallState.isNightTime(clock)) {
            return false;
        }
        int night = NightfallState.get(level.getServer()).currentNightNumber(clock);
        return NightModifier.forNightOrNull(night, cfg) == NightModifier.DARKNESS;
    }

    /** Sends the active modifier to clients only when it changed for that player. */
    private static void syncVisuals(MinecraftServer server) {
        NightfallConfig cfg = NightfallMod.config();
        String active = "";
        if (cfg.enabled && cfg.modifiersEnabled) {
            ServerLevel level = server.overworld();
            long clock = level.getOverworldClockTime();
            if (NightfallState.isNightTime(clock)) {
                int night = NightfallState.get(server).currentNightNumber(clock);
                NightModifier modifier = NightModifier.forNightOrNull(night, cfg);
                if (modifier != null) {
                    active = modifier.id();
                }
            }
        }
        Set<UUID> online = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID uuid = player.getUUID();
            online.add(uuid);
            String previous = SENT.get(uuid);
            if (previous != null && previous.equals(active)) {
                continue;
            }
            SENT.put(uuid, active);
            ServerPlayNetworking.send(player, new ModifierVisualPayload(active));
        }
        SENT.keySet().removeIf(uuid -> !online.contains(uuid));
    }
}
