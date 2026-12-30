package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfilesTest {
    @Test
    void defaultConfigMatchesNormalProfile() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(Profiles.NORMAL, Profiles.activeProfile(cfg));
        assertEquals(3, cfg.profiles.size());
        assertTrue(cfg.profiles.containsKey(Profiles.CHILL));
        assertTrue(cfg.profiles.containsKey(Profiles.NORMAL));
        assertTrue(cfg.profiles.containsKey(Profiles.HARDCORE));
        assertEquals("normal", cfg.defaultProfile);
    }

    @Test
    void applyingChillChangesCurveAndIsDetected() {
        NightfallConfig cfg = new NightfallConfig();
        Profiles.Profile chill = Profiles.byName(cfg, " CHILL ");
        assertNotNull(chill);
        Profiles.apply(cfg, chill);
        assertEquals(0.25, cfg.hpPerNight);
        assertEquals(10.0, cfg.hpCap);
        assertEquals(0.1, cfg.damagePerNight);
        assertEquals(2.0, cfg.damageCap);
        assertEquals(0.0025, cfg.speedPerNight);
        assertEquals(0.08, cfg.speedCap);
        assertEquals(0.08, cfg.eliteChance);
        assertEquals(1.0, cfg.bloodMoonSpawnMultiplier);
        assertEquals(Profiles.CHILL, Profiles.activeProfile(cfg));
    }

    @Test
    void applyingHardcoreThenNormalRoundTrips() {
        NightfallConfig cfg = new NightfallConfig();
        Profiles.apply(cfg, Profiles.byName(cfg, "hardcore"));
        assertEquals(0.75, cfg.hpPerNight);
        assertEquals(40.0, cfg.hpCap);
        assertEquals(0.4, cfg.damagePerNight);
        assertEquals(8.0, cfg.damageCap);
        assertEquals(0.25, cfg.eliteChance);
        assertEquals(3.0, cfg.bloodMoonSpawnMultiplier);
        assertEquals(Profiles.HARDCORE, Profiles.activeProfile(cfg));
        Profiles.apply(cfg, Profiles.byName(cfg, "normal"));
        assertEquals(Profiles.NORMAL, Profiles.activeProfile(cfg));
    }

    @Test
    void editedValuesAreReportedAsCustom() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.hpCap = 33.0;
        assertEquals(Profiles.CUSTOM, Profiles.activeProfile(cfg));
    }

    @Test
    void unknownProfileIsNull() {
        NightfallConfig cfg = new NightfallConfig();
        assertNull(Profiles.byName(cfg, "nightmare"));
        assertNull(Profiles.byName(cfg, null));
    }

    @Test
    void validateRestoresMissingDefaultsAndNormalizesNames() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.profiles = new LinkedHashMap<>();
        Profiles.Profile custom = new Profiles.Profile(1.0, 50.0, 0.5, 10.0, 0.01, 0.3, 5.0, -2.0);
        cfg.profiles.put("  MyMode ", custom);
        cfg.defaultProfile = " DoesNotExist ";
        cfg.validate();
        assertTrue(cfg.profiles.containsKey("mymode"));
        assertTrue(cfg.profiles.containsKey("chill"));
        assertTrue(cfg.profiles.containsKey("normal"));
        assertTrue(cfg.profiles.containsKey("hardcore"));
        assertEquals(1.0, cfg.profiles.get("mymode").eliteChance);
        assertEquals(0.0, cfg.profiles.get("mymode").bloodMoonSpawnMultiplier);
        assertEquals(Profiles.NORMAL, cfg.defaultProfile);
    }

    @Test
    void defaultProfileIsAppliedOnlyOnFreshConfig() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.defaultProfile = "hardcore";
        cfg.applyDefaultProfile();
        assertEquals(0.75, cfg.hpPerNight);
        assertEquals(40.0, cfg.hpCap);
        assertEquals(Profiles.HARDCORE, Profiles.activeProfile(cfg));
        assertFalse(cfg.profiles.isEmpty());
    }

    @Test
    void copyFromCopiesProfilesIndependently() {
        NightfallConfig source = new NightfallConfig();
        NightfallConfig target = new NightfallConfig();
        target.copyFrom(source);
        target.profiles.get("chill").hpCap = 99.0;
        assertEquals(10.0, source.profiles.get("chill").hpCap);
    }
}
