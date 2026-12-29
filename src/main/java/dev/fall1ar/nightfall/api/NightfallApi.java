package dev.fall1ar.nightfall.api;

import dev.fall1ar.nightfall.DifficultyCurve;
import dev.fall1ar.nightfall.NightfallConfig;
import dev.fall1ar.nightfall.NightModifier;
import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.NightfallState;
import net.minecraft.server.MinecraftServer;

/**
 * Stable public API for reading Nightfall state from other mods, command
 * blocks or integrations. Methods in this class are kept source-compatible
 * within the 1.x line.
 */
public final class NightfallApi {
    private NightfallApi() {
    }

    /** Immutable view of the current Nightfall state. */
    public record Snapshot(
            boolean enabled,
            int survivedNights,
            int currentNight,
            boolean night,
            boolean bloodMoonActive,
            boolean bloodMoonNight,
            boolean eliteNight,
            boolean bossNight,
            double hpBonus,
            double damageBonus,
            double speedBonus,
            String modifier,
            int bossKills,
            int bestNight
    ) {
    }

    /** Takes a snapshot of the given server's overworld state. */
    public static Snapshot snapshot(MinecraftServer server) {
        NightfallConfig cfg = NightfallMod.config();
        NightfallState state = NightfallState.get(server);
        long clock = server.overworld().getOverworldClockTime();
        boolean night = NightfallState.isNightTime(clock);
        int currentNight = state.currentNightNumber(clock);
        NightModifier modifier = NightModifier.forNightOrNull(currentNight, cfg);
        return new Snapshot(
                cfg.enabled,
                state.getNight(),
                currentNight,
                night,
                state.isBloodMoonActive(),
                DifficultyCurve.isBloodMoonNight(currentNight, cfg),
                DifficultyCurve.isEliteNight(currentNight, cfg),
                DifficultyCurve.isBossNight(currentNight, cfg),
                DifficultyCurve.hpBonus(currentNight, cfg),
                DifficultyCurve.damageBonus(currentNight, cfg),
                DifficultyCurve.speedBonus(currentNight, cfg),
                modifier == null ? "" : modifier.id(),
                state.getBossKills(),
                state.getBestNight()
        );
    }

    /** Number of nights survived so far (0 before the first dawn). */
    public static int getSurvivedNights(MinecraftServer server) {
        return NightfallState.get(server).getNight();
    }

    /** Night number currently used for bonuses (next night during the day). */
    public static int getCurrentNight(MinecraftServer server) {
        return NightfallState.get(server).currentNightNumber(server.overworld().getOverworldClockTime());
    }

    public static boolean isNight(MinecraftServer server) {
        return NightfallState.isNightTime(server.overworld().getOverworldClockTime());
    }

    public static boolean isBloodMoonActive(MinecraftServer server) {
        return NightfallState.get(server).isBloodMoonActive();
    }

    public static boolean isEliteNight(int night) {
        return DifficultyCurve.isEliteNight(night, NightfallMod.config());
    }

    public static boolean isBossNight(int night) {
        return DifficultyCurve.isBossNight(night, NightfallMod.config());
    }

    /** Number of bosses slain in this world. */
    public static int getBossKills(MinecraftServer server) {
        return NightfallState.get(server).getBossKills();
    }

    /** Highest night counter this world has ever reached (world record). */
    public static int getBestNight(MinecraftServer server) {
        return NightfallState.get(server).getBestNight();
    }

    /** Night modifier id for a night ({@code ""} when none applies). */
    public static String modifierId(int night) {
        NightModifier modifier = NightModifier.forNightOrNull(night, NightfallMod.config());
        return modifier == null ? "" : modifier.id();
    }

    public static boolean isBloodMoonNight(int night) {
        return DifficultyCurve.isBloodMoonNight(night, NightfallMod.config());
    }

    public static double hpBonus(int night) {
        return DifficultyCurve.hpBonus(night, NightfallMod.config());
    }

    public static double damageBonus(int night) {
        return DifficultyCurve.damageBonus(night, NightfallMod.config());
    }

    public static double speedBonus(int night) {
        return DifficultyCurve.speedBonus(night, NightfallMod.config());
    }
}
