package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossNightHandlerTest {
    @Test
    void bossNightIsEvery25NightsByDefault() {
        NightfallConfig cfg = new NightfallConfig();
        assertFalse(DifficultyCurve.isBossNight(1, cfg));
        assertFalse(DifficultyCurve.isBossNight(24, cfg));
        assertTrue(DifficultyCurve.isBossNight(25, cfg));
        assertTrue(DifficultyCurve.isBossNight(50, cfg));
        assertEquals(25, DifficultyCurve.nextBossNight(1, cfg));
        assertEquals(25, DifficultyCurve.nextBossNight(25, cfg));
        assertEquals(50, DifficultyCurve.nextBossNight(26, cfg));
    }

    @Test
    void bossNightCanBeDisabled() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.bossNightEnabled = false;
        assertFalse(DifficultyCurve.isBossNight(25, cfg));
        assertEquals(0, DifficultyCurve.nextBossNight(25, cfg));
        cfg.bossNightEnabled = true;
        cfg.bossNightEveryNights = 0;
        assertFalse(DifficultyCurve.isBossNight(25, cfg));
        assertEquals(0, DifficultyCurve.nextBossNight(25, cfg));
    }

    @Test
    void bossHealthFollowsCurveAndMultiplier() {
        NightfallConfig cfg = new NightfallConfig();
        // Night 25: hp bonus is 12.5, (20 + 12.5) * 4 = 130
        assertEquals(130.0, BossNightHandler.bossHealth(25, cfg), 1e-9);
        // Night 100: hp bonus is capped at 20, (20 + 20) * 4 = 160
        assertEquals(160.0, BossNightHandler.bossHealth(100, cfg), 1e-9);
        cfg.bossHealthMultiplier = 2.0;
        assertEquals(80.0, BossNightHandler.bossHealth(100, cfg), 1e-9);
    }

    @Test
    void permanentRewardIsPerKillAndCapped() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(0.0, BossNightHandler.bossBonusHealth(0, cfg), 1e-9);
        assertEquals(1.0, BossNightHandler.bossBonusHealth(1, cfg), 1e-9);
        assertEquals(5.0, BossNightHandler.bossBonusHealth(5, cfg), 1e-9);
        assertEquals(5.0, BossNightHandler.bossBonusHealth(9, cfg), 1e-9);
        cfg.bossKillBonusHealth = 0.0;
        assertEquals(0.0, BossNightHandler.bossBonusHealth(3, cfg), 1e-9);
    }

    @Test
    void bossMobOnlyAcceptsZombieOrSkeleton() {
        assertEquals("minecraft:zombie", NightfallConfig.normalizeBossMob(null));
        assertEquals("minecraft:zombie", NightfallConfig.normalizeBossMob("minecraft:zombie"));
        assertEquals("minecraft:skeleton", NightfallConfig.normalizeBossMob(" SKELETON "));
        assertEquals("minecraft:skeleton", NightfallConfig.normalizeBossMob("minecraft:skeleton"));
        assertEquals("minecraft:zombie", NightfallConfig.normalizeBossMob("minecraft:creeper"));
        assertEquals("minecraft:zombie", NightfallConfig.normalizeBossMob(""));
    }

    @Test
    void configClampsBossValues() {
        NightfallConfig cfg = new NightfallConfig();
        assertTrue(cfg.bossNightEnabled);
        assertEquals(25, cfg.bossNightEveryNights);
        assertEquals(4.0, cfg.bossHealthMultiplier);
        assertEquals("minecraft:zombie", cfg.bossMob);
        assertEquals(1.0, cfg.bossKillBonusHealth);
        assertEquals(5.0, cfg.bossKillBonusHealthCap);

        cfg.bossNightEveryNights = -3;
        cfg.bossHealthMultiplier = 0.1;
        cfg.bossMob = "Minecraft:Skeleton";
        cfg.bossKillBonusHealth = -1.0;
        cfg.bossKillBonusHealthCap = -2.0;
        cfg.validate();
        assertEquals(0, cfg.bossNightEveryNights);
        assertEquals(1.0, cfg.bossHealthMultiplier);
        assertEquals("minecraft:skeleton", cfg.bossMob);
        assertEquals(0.0, cfg.bossKillBonusHealth);
        assertEquals(0.0, cfg.bossKillBonusHealthCap);

        cfg.bossHealthMultiplier = 999.0;
        cfg.validate();
        assertEquals(50.0, cfg.bossHealthMultiplier);
    }
}
