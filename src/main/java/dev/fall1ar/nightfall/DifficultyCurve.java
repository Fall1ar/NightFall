package dev.fall1ar.nightfall;

/**
 * Pure bonus formulas and event schedule helpers. They do not depend on
 * Minecraft classes, so they are covered by plain unit tests.
 */
public final class DifficultyCurve {
    private DifficultyCurve() {
    }

    /** Extra max health for a mob on the given night. */
    public static double hpBonus(int night, NightfallConfig cfg) {
        return Math.min(Math.max(night, 0) * cfg.hpPerNight, cfg.hpCap);
    }

    /** Extra attack damage for a mob on the given night. */
    public static double damageBonus(int night, NightfallConfig cfg) {
        return Math.min(Math.max(night, 0) * cfg.damagePerNight, cfg.damageCap);
    }

    /** Movement speed bonus fraction (0.05 = +5%). */
    public static double speedBonus(int night, NightfallConfig cfg) {
        return Math.min(Math.max(night, 0) * cfg.speedPerNight, cfg.speedCap);
    }

    /** Multiplier applied to a mob's base movement speed. */
    public static double speedMultiplier(int night, NightfallConfig cfg) {
        return 1.0 + speedBonus(night, cfg);
    }

    /** Whether the given night is an elite night. */
    public static boolean isEliteNight(int night, NightfallConfig cfg) {
        return cfg.eliteMobsEnabled
                && cfg.eliteEveryNights > 0
                && night > 0
                && night % cfg.eliteEveryNights == 0;
    }

    /** Whether the given night is a blood moon night. */
    public static boolean isBloodMoonNight(int night, NightfallConfig cfg) {
        return cfg.bloodMoonEnabled
                && cfg.bloodMoonEveryNights > 0
                && night > 0
                && night % cfg.bloodMoonEveryNights == 0;
    }

    /** Whether the given night is a boss night. */
    public static boolean isBossNight(int night, NightfallConfig cfg) {
        return cfg.bossNightEnabled
                && cfg.bossNightEveryNights > 0
                && night > 0
                && night % cfg.bossNightEveryNights == 0;
    }

    /** Whether the given night is an event night (a blood moon or a boss night). */
    public static boolean isEventNight(int night, NightfallConfig cfg) {
        return isBloodMoonNight(night, cfg) || isBossNight(night, cfg);
    }

    /**
     * Smallest multiple of {@code every} that is greater than or equal to {@code night}
     * (always at least one interval). Returns {@code 0} when the event is disabled.
     */
    public static int nextEventNight(int night, int every) {
        if (every <= 0) {
            return 0;
        }
        int base = Math.max(night, 1);
        int remainder = base % every;
        return remainder == 0 ? base : base + (every - remainder);
    }

    /**
     * Number of extra blood moon spawn attempts for one interval.
     * The whole part is always used; the fractional part is used when {@code roll}
     * (0..1) is below it. A multiplier of 2.0 therefore gives exactly two attempts.
     */
    public static int bloodMoonSpawnAttempts(double multiplier, double roll) {
        if (multiplier <= 0.0) {
            return 0;
        }
        int whole = (int) Math.floor(multiplier);
        double fraction = multiplier - whole;
        if (fraction > 0.0 && roll < fraction) {
            whole++;
        }
        return whole;
    }
    /** Next elite night at or after {@code night}, or 0 when elites are disabled. */
    public static int nextEliteNight(int night, NightfallConfig cfg) {
        return cfg.eliteMobsEnabled ? nextEventNight(night, cfg.eliteEveryNights) : 0;
    }

    /** Next blood moon at or after {@code night}, or 0 when blood moons are disabled. */
    public static int nextBloodMoonNight(int night, NightfallConfig cfg) {
        return cfg.bloodMoonEnabled ? nextEventNight(night, cfg.bloodMoonEveryNights) : 0;
    }

    /** Next boss night at or after {@code night}, or 0 when boss nights are disabled. */
    public static int nextBossNight(int night, NightfallConfig cfg) {
        return cfg.bossNightEnabled ? nextEventNight(night, cfg.bossNightEveryNights) : 0;
    }
}
