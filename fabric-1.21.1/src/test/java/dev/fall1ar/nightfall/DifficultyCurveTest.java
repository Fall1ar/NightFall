package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DifficultyCurveTest {
    private static final double EPS = 1e-9;

    @Test
    void defaultCurveMatchesDesignTable() {
        NightfallConfig cfg = new NightfallConfig();

        assertEquals(0.0, DifficultyCurve.hpBonus(0, cfg), EPS);
        assertEquals(0.5, DifficultyCurve.hpBonus(1, cfg), EPS);
        assertEquals(2.5, DifficultyCurve.hpBonus(5, cfg), EPS);
        assertEquals(5.0, DifficultyCurve.hpBonus(10, cfg), EPS);
        assertEquals(10.0, DifficultyCurve.hpBonus(20, cfg), EPS);
        assertEquals(20.0, DifficultyCurve.hpBonus(40, cfg), EPS);
        assertEquals(20.0, DifficultyCurve.hpBonus(100, cfg), EPS);

        assertEquals(0.25, DifficultyCurve.damageBonus(1, cfg), EPS);
        assertEquals(1.25, DifficultyCurve.damageBonus(5, cfg), EPS);
        assertEquals(2.5, DifficultyCurve.damageBonus(10, cfg), EPS);
        assertEquals(4.0, DifficultyCurve.damageBonus(20, cfg), EPS);
        assertEquals(4.0, DifficultyCurve.damageBonus(100, cfg), EPS);

        assertEquals(0.005, DifficultyCurve.speedBonus(1, cfg), EPS);
        assertEquals(0.05, DifficultyCurve.speedBonus(10, cfg), EPS);
        assertEquals(0.10, DifficultyCurve.speedBonus(20, cfg), EPS);
        assertEquals(0.15, DifficultyCurve.speedBonus(40, cfg), EPS);
        assertEquals(0.15, DifficultyCurve.speedBonus(100, cfg), EPS);

        assertEquals(1.05, DifficultyCurve.speedMultiplier(10, cfg), EPS);
        assertEquals(1.15, DifficultyCurve.speedMultiplier(100, cfg), EPS);
    }

    @Test
    void negativeNightGivesNoBonus() {
        NightfallConfig cfg = new NightfallConfig();

        assertEquals(0.0, DifficultyCurve.hpBonus(-5, cfg), EPS);
        assertEquals(0.0, DifficultyCurve.damageBonus(-5, cfg), EPS);
        assertEquals(0.0, DifficultyCurve.speedBonus(-5, cfg), EPS);
        assertEquals(1.0, DifficultyCurve.speedMultiplier(-5, cfg), EPS);
    }

    @Test
    void capsHoldWithCustomConfig() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.hpPerNight = 1.0;
        cfg.hpCap = 7.5;
        cfg.damagePerNight = 0.5;
        cfg.damageCap = 2.0;
        cfg.speedPerNight = 0.01;
        cfg.speedCap = 0.03;

        assertEquals(7.5, DifficultyCurve.hpBonus(100, cfg), EPS);
        assertEquals(2.0, DifficultyCurve.damageBonus(100, cfg), EPS);
        assertEquals(0.03, DifficultyCurve.speedBonus(100, cfg), EPS);
        assertEquals(1.03, DifficultyCurve.speedMultiplier(100, cfg), EPS);
        assertEquals(3.0, DifficultyCurve.hpBonus(3, cfg), EPS);
    }

    @Test
    void zeroCoefficientsDisableBonuses() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.hpPerNight = 0.0;
        cfg.damagePerNight = 0.0;
        cfg.speedPerNight = 0.0;

        assertEquals(0.0, DifficultyCurve.hpBonus(30, cfg), EPS);
        assertEquals(0.0, DifficultyCurve.damageBonus(30, cfg), EPS);
        assertEquals(1.0, DifficultyCurve.speedMultiplier(30, cfg), EPS);
    }
}
