package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NightModifierTest {
    @Test
    void sameNightAlwaysRollsTheSameModifier() {
        NightfallConfig cfg = new NightfallConfig();
        for (int night = 1; night <= 500; night++) {
            if (DifficultyCurve.isBloodMoonNight(night, cfg)) {
                continue;
            }
            Optional<NightModifier> first = NightModifier.forNight(night, cfg);
            assertTrue(first.isPresent());
            for (int repeat = 0; repeat < 3; repeat++) {
                assertEquals(first.get(), NightModifier.forNight(night, cfg).orElseThrow());
            }
        }
    }

    @Test
    void everyModifierAppearsAcrossNights() {
        NightfallConfig cfg = new NightfallConfig();
        Set<NightModifier> seen = new HashSet<>();
        for (int night = 1; night <= 200; night++) {
            if (DifficultyCurve.isBloodMoonNight(night, cfg)) {
                continue;
            }
            seen.add(NightModifier.forNight(night, cfg).orElseThrow());
        }
        assertEquals(Set.of(NightModifier.values()), seen);
    }

    @Test
    void bloodMoonNightsSkipModifiers() {
        NightfallConfig cfg = new NightfallConfig();
        assertTrue(NightModifier.forNight(10, cfg).isEmpty());
        assertTrue(NightModifier.forNight(20, cfg).isEmpty());
        assertTrue(NightModifier.forNight(30, cfg).isEmpty());
    }

    @Test
    void disablingModifiersTurnsThemOff() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.modifiersEnabled = false;
        for (int night = 1; night <= 50; night++) {
            assertTrue(NightModifier.forNight(night, cfg).isEmpty());
        }
        assertTrue(NightModifier.forNight(0, cfg).isEmpty());
    }

    @Test
    void allowedListLimitsThePoolAndEmptyMeansAll() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(NightModifier.values().length, NightModifier.allowed(cfg).size());

        cfg.allowedModifiers = new ArrayList<>(List.of("FOG", " swift ", "not_a_modifier"));
        cfg.validate();
        assertEquals(List.of("fog", "swift"), cfg.allowedModifiers);
        assertEquals(List.of(NightModifier.FOG, NightModifier.SWIFT), NightModifier.allowed(cfg));
        for (int night = 1; night <= 100; night++) {
            if (DifficultyCurve.isBloodMoonNight(night, cfg)) {
                continue;
            }
            NightModifier picked = NightModifier.forNight(night, cfg).orElseThrow();
            assertTrue(picked == NightModifier.FOG || picked == NightModifier.SWIFT);
        }
    }

    @Test
    void emptyPoolAfterValidationMeansAllModifiers() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.allowedModifiers = new ArrayList<>(List.of("nonsense"));
        cfg.validate();
        assertTrue(cfg.allowedModifiers.isEmpty());
        assertEquals(NightModifier.values().length, NightModifier.allowed(cfg).size());
    }

    @Test
    void idsResolveCaseInsensitively() {
        assertEquals(Optional.of(NightModifier.SWARM), NightModifier.byId(" SWARM "));
        assertTrue(NightModifier.byId("unknown").isEmpty());
        assertTrue(NightModifier.byId(null).isEmpty());
        assertEquals("nightfall.modifier.fog", NightModifier.FOG.translationKey());
    }

    @Test
    void armoredModifierRaisesEliteChance() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(0.15, EliteMobHandler.eliteChance(5, cfg, null), 1e-9);
        assertEquals(0.45, EliteMobHandler.eliteChance(5, cfg, NightModifier.ARMORED), 1e-9);
        cfg.eliteChance = 0.5;
        assertEquals(1.0, EliteMobHandler.eliteChance(5, cfg, NightModifier.ARMORED), 1e-9);
        // Armored nights give elites even when the night is not an elite night.
        assertTrue(EliteMobHandler.shouldMakeElite(4, cfg, 0.2, NightModifier.ARMORED));
        assertFalse(EliteMobHandler.shouldMakeElite(4, cfg, 0.6, NightModifier.ARMORED));
        assertFalse(EliteMobHandler.shouldMakeElite(4, cfg, 0.2, NightModifier.FOG));
        // Other modifiers never lower the elite chance on elite nights.
        assertEquals(EliteMobHandler.shouldMakeElite(5, cfg, 0.3),
                EliteMobHandler.shouldMakeElite(5, cfg, 0.3, NightModifier.SWIFT));
    }

    @Test
    void modifierConfigDefaultsAndClamps() {
        NightfallConfig cfg = new NightfallConfig();
        assertTrue(cfg.modifiersEnabled);
        assertTrue(cfg.allowedModifiers.isEmpty());
        assertEquals(0.25, cfg.swiftSpeedBonus);
        assertEquals(3.0, cfg.armoredEliteMultiplier);
        assertEquals(2.0, cfg.swarmSpawnMultiplier);

        cfg.swiftSpeedBonus = -1.0;
        cfg.armoredEliteMultiplier = 0.0;
        cfg.swarmSpawnMultiplier = 99.0;
        cfg.allowedModifiers = null;
        cfg.validate();
        assertEquals(0.0, cfg.swiftSpeedBonus);
        assertEquals(1.0, cfg.armoredEliteMultiplier);
        assertEquals(10.0, cfg.swarmSpawnMultiplier);
        assertTrue(cfg.allowedModifiers.isEmpty());
    }
}
