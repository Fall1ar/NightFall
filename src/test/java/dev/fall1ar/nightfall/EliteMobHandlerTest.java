package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EliteMobHandlerTest {
    @Test
    void gearTierScalesWithNight() {
        assertEquals(0, EliteMobHandler.tierForNight(5));
        assertEquals(0, EliteMobHandler.tierForNight(14));
        assertEquals(1, EliteMobHandler.tierForNight(15));
        assertEquals(1, EliteMobHandler.tierForNight(29));
        assertEquals(2, EliteMobHandler.tierForNight(30));
        assertEquals(2, EliteMobHandler.tierForNight(100));
    }

    @Test
    void eliteRollOnlyAppliesOnEliteNights() {
        NightfallConfig cfg = new NightfallConfig();
        assertFalse(EliteMobHandler.shouldMakeElite(4, cfg, 0.0));
        assertTrue(EliteMobHandler.shouldMakeElite(5, cfg, 0.0));
        assertTrue(EliteMobHandler.shouldMakeElite(5, cfg, 0.149));
        assertFalse(EliteMobHandler.shouldMakeElite(5, cfg, 0.15));
        assertFalse(EliteMobHandler.shouldMakeElite(5, cfg, 0.99));
    }

    @Test
    void eliteRollRespectsChanceAndToggle() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.eliteChance = 1.0;
        assertTrue(EliteMobHandler.shouldMakeElite(10, cfg, 0.999));
        cfg.eliteChance = 0.0;
        assertFalse(EliteMobHandler.shouldMakeElite(10, cfg, 0.0));
        cfg.eliteChance = 1.0;
        cfg.eliteMobsEnabled = false;
        assertFalse(EliteMobHandler.shouldMakeElite(10, cfg, 0.0));
    }
}
