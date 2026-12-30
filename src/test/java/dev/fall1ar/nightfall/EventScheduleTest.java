package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventScheduleTest {
    @Test
    void eliteNightsHappenEveryFiveNightsByDefault() {
        NightfallConfig cfg = new NightfallConfig();
        assertFalse(DifficultyCurve.isEliteNight(0, cfg));
        assertFalse(DifficultyCurve.isEliteNight(1, cfg));
        assertFalse(DifficultyCurve.isEliteNight(4, cfg));
        assertTrue(DifficultyCurve.isEliteNight(5, cfg));
        assertFalse(DifficultyCurve.isEliteNight(6, cfg));
        assertTrue(DifficultyCurve.isEliteNight(10, cfg));
        assertTrue(DifficultyCurve.isEliteNight(100, cfg));
    }

    @Test
    void bloodMoonsHappenEveryTenNightsByDefault() {
        NightfallConfig cfg = new NightfallConfig();
        assertFalse(DifficultyCurve.isBloodMoonNight(0, cfg));
        assertFalse(DifficultyCurve.isBloodMoonNight(5, cfg));
        assertTrue(DifficultyCurve.isBloodMoonNight(10, cfg));
        assertTrue(DifficultyCurve.isBloodMoonNight(20, cfg));
        assertFalse(DifficultyCurve.isBloodMoonNight(21, cfg));
    }

    @Test
    void disablingEventsTurnsThemOff() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.eliteMobsEnabled = false;
        cfg.bloodMoonEnabled = false;
        assertFalse(DifficultyCurve.isEliteNight(5, cfg));
        assertFalse(DifficultyCurve.isBloodMoonNight(10, cfg));
        assertEquals(0, DifficultyCurve.nextEliteNight(5, cfg));
        assertEquals(0, DifficultyCurve.nextBloodMoonNight(10, cfg));
    }

    @Test
    void zeroIntervalDisablesEventsEvenWhenEnabled() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.eliteEveryNights = 0;
        cfg.bloodMoonEveryNights = 0;
        assertFalse(DifficultyCurve.isEliteNight(5, cfg));
        assertFalse(DifficultyCurve.isBloodMoonNight(10, cfg));
        assertEquals(0, DifficultyCurve.nextEventNight(5, 0));
        assertEquals(0, DifficultyCurve.nextEventNight(5, -3));
    }

    @Test
    void nextEventNightRoundsUp() {
        assertEquals(5, DifficultyCurve.nextEventNight(1, 5));
        assertEquals(5, DifficultyCurve.nextEventNight(4, 5));
        assertEquals(5, DifficultyCurve.nextEventNight(5, 5));
        assertEquals(10, DifficultyCurve.nextEventNight(6, 5));
        assertEquals(10, DifficultyCurve.nextEventNight(10, 10));
        assertEquals(20, DifficultyCurve.nextEventNight(11, 10));
        assertEquals(1, DifficultyCurve.nextEventNight(0, 1));
    }

    @Test
    void nextHelpersUseConfiguredIntervals() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.eliteEveryNights = 3;
        cfg.bloodMoonEveryNights = 7;
        assertEquals(6, DifficultyCurve.nextEliteNight(5, cfg));
        assertEquals(14, DifficultyCurve.nextBloodMoonNight(10, cfg));
    }

    @Test
    void eventNightsAreBloodMoonsOrBossNights() {
        NightfallConfig cfg = new NightfallConfig();
        assertFalse(DifficultyCurve.isEventNight(0, cfg));
        assertFalse(DifficultyCurve.isEventNight(5, cfg));
        assertTrue(DifficultyCurve.isEventNight(10, cfg));
        assertTrue(DifficultyCurve.isEventNight(25, cfg));
        cfg.bloodMoonEnabled = false;
        cfg.bossNightEnabled = false;
        assertFalse(DifficultyCurve.isEventNight(10, cfg));
        assertFalse(DifficultyCurve.isEventNight(25, cfg));
    }
}
