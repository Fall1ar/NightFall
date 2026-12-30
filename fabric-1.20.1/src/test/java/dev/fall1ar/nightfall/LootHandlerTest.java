package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootHandlerTest {
    @Test
    void xpBonusGrowsWithNightAndCaps() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(0.0, LootHandler.xpBonusMultiplier(0, cfg), 1e-9);
        assertEquals(0.05, LootHandler.xpBonusMultiplier(1, cfg), 1e-9);
        assertEquals(0.5, LootHandler.xpBonusMultiplier(10, cfg), 1e-9);
        assertEquals(1.0, LootHandler.xpBonusMultiplier(20, cfg), 1e-9);
        assertEquals(1.0, LootHandler.xpBonusMultiplier(40, cfg), 1e-9);
    }

    @Test
    void xpBonusCanBeDisabled() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.xpBonusEnabled = false;
        assertEquals(0.0, LootHandler.xpBonusMultiplier(10, cfg), 1e-9);
        assertEquals(0, LootHandler.extraXp(5, 10, cfg));
    }

    @Test
    void extraXpRoundsBaseXp() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(3, LootHandler.extraXp(5, 10, cfg)); // 5 * 0.5 = 2.5 -> 3
        assertEquals(0, LootHandler.extraXp(5, 1, cfg)); // 5 * 0.05 = 0.25 -> 0
        assertEquals(10, LootHandler.extraXp(10, 20, cfg)); // capped at +100%
        assertEquals(0, LootHandler.extraXp(0, 10, cfg));
        assertEquals(0, LootHandler.extraXp(5, 0, cfg));
    }

    @Test
    void eliteLootChanceRoll() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(0.35, cfg.eliteLootChance);
        assertTrue(LootHandler.shouldDropEliteLoot(cfg, 0.0));
        assertTrue(LootHandler.shouldDropEliteLoot(cfg, 0.34));
        assertFalse(LootHandler.shouldDropEliteLoot(cfg, 0.35));
        assertFalse(LootHandler.shouldDropEliteLoot(cfg, 0.9));
        cfg.eliteLootEnabled = false;
        assertFalse(LootHandler.shouldDropEliteLoot(cfg, 0.0));
        cfg.eliteLootEnabled = true;
        cfg.eliteLootChance = 0.0;
        assertFalse(LootHandler.shouldDropEliteLoot(cfg, 0.0));
    }

    @Test
    void eliteDropKindsFollowRoll() {
        assertEquals(LootHandler.EliteDrop.ENCHANTED_GEAR, LootHandler.rollEliteDrop(0.0));
        assertEquals(LootHandler.EliteDrop.ENCHANTED_GEAR, LootHandler.rollEliteDrop(0.39));
        assertEquals(LootHandler.EliteDrop.VALUABLE, LootHandler.rollEliteDrop(0.4));
        assertEquals(LootHandler.EliteDrop.VALUABLE, LootHandler.rollEliteDrop(0.79));
        assertEquals(LootHandler.EliteDrop.EXPERIENCE, LootHandler.rollEliteDrop(0.8));
        assertEquals(LootHandler.EliteDrop.EXPERIENCE, LootHandler.rollEliteDrop(0.99));
    }

    @Test
    void configClampsRewardValues() {
        NightfallConfig cfg = new NightfallConfig();
        assertTrue(cfg.xpBonusEnabled);
        assertEquals(0.05, cfg.xpBonusPerNight);
        assertEquals(1.0, cfg.xpBonusCap);
        assertTrue(cfg.eliteLootEnabled);
        assertTrue(cfg.bloodMoonSurvivorBuffEnabled);
        assertEquals(300, cfg.bloodMoonSurvivorBuffSeconds);

        cfg.xpBonusPerNight = -1.0;
        cfg.xpBonusCap = -1.0;
        cfg.eliteLootChance = 3.0;
        cfg.bloodMoonSurvivorBuffSeconds = 999999;
        cfg.validate();
        assertEquals(0.0, cfg.xpBonusPerNight);
        assertEquals(0.0, cfg.xpBonusCap);
        assertEquals(1.0, cfg.eliteLootChance);
        assertEquals(3600, cfg.bloodMoonSurvivorBuffSeconds);
    }
}
