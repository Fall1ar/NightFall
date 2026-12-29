package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NightBossBarTest {
    private static final float EPS = 1e-6f;

    @Test
    void progressIsFullDuringTheDay() {
        assertEquals(1.0f, NightBossBar.progressOf(0), EPS);
        assertEquals(1.0f, NightBossBar.progressOf(6000), EPS);
        assertEquals(1.0f, NightBossBar.progressOf(11999), EPS);
    }

    @Test
    void progressRunsFromZeroAtSunsetToOneAtDawn() {
        assertEquals(0.0f, NightBossBar.progressOf(12000), EPS);
        assertEquals(0.5f, NightBossBar.progressOf(18000), EPS);
        assertEquals(11999 / 12000.0f, NightBossBar.progressOf(23999), EPS);
        assertEquals(1.0f, NightBossBar.progressOf(24000), EPS);
    }

    @Test
    void progressWrapsAcrossDays() {
        assertEquals(0.0f, NightBossBar.progressOf(24000 + 12000), EPS);
        assertEquals(0.5f, NightBossBar.progressOf(24000 + 18000), EPS);
        assertEquals(11999 / 12000.0f, NightBossBar.progressOf(-1), EPS);
        assertEquals(0.0f, NightBossBar.progressOf(24000 * 100 + 12000), EPS);
    }
}
