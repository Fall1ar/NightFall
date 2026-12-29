package dev.fall1ar.nightfall;

/**
 * Чистые формулы бонусов. Не зависят от классов Minecraft, поэтому
 * покрываются обычными юнит-тестами.
 */
public final class DifficultyCurve {
    private DifficultyCurve() {
    }

    /** Прибавка к максимальному здоровью моба на указанной ночи. */
    public static double hpBonus(int night, NightfallConfig cfg) {
        return Math.min(Math.max(night, 0) * cfg.hpPerNight, cfg.hpCap);
    }

    /** Прибавка к базовому урону атаки моба. */
    public static double damageBonus(int night, NightfallConfig cfg) {
        return Math.min(Math.max(night, 0) * cfg.damagePerNight, cfg.damageCap);
    }

    /** Доля прибавки к скорости (0.05 = +5%). */
    public static double speedBonus(int night, NightfallConfig cfg) {
        return Math.min(Math.max(night, 0) * cfg.speedPerNight, cfg.speedCap);
    }

    /** Множитель базовой скорости моба. */
    public static double speedMultiplier(int night, NightfallConfig cfg) {
        return 1.0 + speedBonus(night, cfg);
    }
}
