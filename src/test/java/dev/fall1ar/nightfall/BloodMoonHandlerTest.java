package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BloodMoonHandlerTest {
    @Test
    void wholeMultiplierGivesExactAttempts() {
        assertEquals(2, DifficultyCurve.bloodMoonSpawnAttempts(2.0, 0.0));
        assertEquals(2, DifficultyCurve.bloodMoonSpawnAttempts(2.0, 0.999999));
        assertEquals(1, DifficultyCurve.bloodMoonSpawnAttempts(1.0, 0.999999));
        assertEquals(3, DifficultyCurve.bloodMoonSpawnAttempts(3.0, 0.5));
    }

    @Test
    void zeroMultiplierDisablesAttempts() {
        assertEquals(0, DifficultyCurve.bloodMoonSpawnAttempts(0.0, 0.0));
        assertEquals(0, DifficultyCurve.bloodMoonSpawnAttempts(-1.0, 0.0));
    }

    @Test
    void fractionalMultiplierRoundsUpSometimes() {
        assertEquals(2, DifficultyCurve.bloodMoonSpawnAttempts(1.5, 0.49));
        assertEquals(1, DifficultyCurve.bloodMoonSpawnAttempts(1.5, 0.5));
        assertEquals(1, DifficultyCurve.bloodMoonSpawnAttempts(1.5, 0.9));
        assertEquals(1, DifficultyCurve.bloodMoonSpawnAttempts(0.5, 0.49));
        assertEquals(0, DifficultyCurve.bloodMoonSpawnAttempts(0.5, 0.5));
        assertTrue(DifficultyCurve.bloodMoonSpawnAttempts(2.0, 0.5) >= 2);
    }
}
