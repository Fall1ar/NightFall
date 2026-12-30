package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NightfallConfigTest {
    @Test
    void defaultsMatchDesign() {
        NightfallConfig cfg = new NightfallConfig();
        assertTrue(cfg.enabled);
        assertTrue(cfg.preventSleepOnEventNights);
        assertEquals(0.5, cfg.hpPerNight);
        assertEquals(20.0, cfg.hpCap);
        assertEquals(0.25, cfg.damagePerNight);
        assertEquals(4.0, cfg.damageCap);
        assertEquals(0.005, cfg.speedPerNight);
        assertEquals(0.15, cfg.speedCap);
        assertEquals(5, cfg.eliteEveryNights);
        assertEquals(0.15, cfg.eliteChance);
        assertEquals(10, cfg.bloodMoonEveryNights);
        assertEquals(2.0, cfg.bloodMoonSpawnMultiplier);
        assertEquals("auto", cfg.language);
        assertEquals(2, cfg.commandPermissionLevel);
        assertEquals(List.of("minecraft:ender_dragon", "minecraft:wither"), cfg.excludedEntities);
    }

    @Test
    void validateClampsUnsafeValues() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.hpPerNight = -1.0;
        cfg.hpCap = -5.0;
        cfg.damagePerNight = -0.1;
        cfg.damageCap = -2.0;
        cfg.speedPerNight = -0.1;
        cfg.speedCap = -0.3;
        cfg.eliteEveryNights = -4;
        cfg.eliteChance = 5.0;
        cfg.bloodMoonEveryNights = -1;
        cfg.bloodMoonSpawnMultiplier = 99.0;
        cfg.bloodMoonMobCap = -10;
        cfg.commandPermissionLevel = 99;
        cfg.language = "  RU-RU ";
        cfg.excludedEntities = new ArrayList<>(List.of(" Minecraft:Zombie ", "minecraft:zombie", "", " "));
        cfg.excludedEntities.add(null);
        cfg.validate();
        assertEquals(0.0, cfg.hpPerNight);
        assertEquals(0.0, cfg.hpCap);
        assertEquals(0.0, cfg.damagePerNight);
        assertEquals(0.0, cfg.damageCap);
        assertEquals(0.0, cfg.speedPerNight);
        assertEquals(0.0, cfg.speedCap);
        assertEquals(0, cfg.eliteEveryNights);
        assertEquals(1.0, cfg.eliteChance);
        assertEquals(0, cfg.bloodMoonEveryNights);
        assertEquals(10.0, cfg.bloodMoonSpawnMultiplier);
        assertEquals(0, cfg.bloodMoonMobCap);
        assertEquals(4, cfg.commandPermissionLevel);
        assertEquals("ru_ru", cfg.language);
        assertEquals(List.of("minecraft:zombie"), cfg.excludedEntities);
    }

    @Test
    void validateHandlesNullsAndNaNs() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.eliteChance = Double.NaN;
        cfg.bloodMoonSpawnMultiplier = Double.NaN;
        cfg.language = "   ";
        cfg.excludedEntities = null;
        cfg.validate();
        assertEquals(0.0, cfg.eliteChance);
        assertEquals(0.0, cfg.bloodMoonSpawnMultiplier);
        assertEquals("auto", cfg.language);
        assertNotNull(cfg.excludedEntities);
        assertTrue(cfg.excludedEntities.isEmpty());
    }

    @Test
    void copyFromCopiesEveryField() {
        NightfallConfig source = new NightfallConfig();
        source.enabled = false;
        source.countOnlyWhenSleeping = true;
        source.preventSleepOnEventNights = false;
        source.hpPerNight = 1.25;
        source.hpCap = 9.0;
        source.damagePerNight = 0.75;
        source.damageCap = 3.0;
        source.speedPerNight = 0.02;
        source.speedCap = 0.25;
        source.announceInChat = false;
        source.eliteMobsEnabled = false;
        source.eliteEveryNights = 7;
        source.eliteChance = 0.3;
        source.bloodMoonEnabled = false;
        source.bloodMoonEveryNights = 12;
        source.bloodMoonSpawnMultiplier = 3.5;
        source.bloodMoonMobCap = 25;
        source.bloodMoonMobsDontBurn = false;
        source.bossBarEnabled = false;
        source.bossBarOnlyAtNight = false;
        source.soundsEnabled = false;
        source.particlesEnabled = false;
        source.language = "de_de";
        source.excludedEntities = new ArrayList<>(List.of("minecraft:zombie"));
        source.commandPermissionLevel = 3;

        NightfallConfig target = new NightfallConfig();
        target.copyFrom(source);

        assertEquals(false, target.enabled);
        assertEquals(true, target.countOnlyWhenSleeping);
        assertEquals(false, target.preventSleepOnEventNights);
        assertEquals(1.25, target.hpPerNight);
        assertEquals(9.0, target.hpCap);
        assertEquals(0.75, target.damagePerNight);
        assertEquals(3.0, target.damageCap);
        assertEquals(0.02, target.speedPerNight);
        assertEquals(0.25, target.speedCap);
        assertEquals(false, target.announceInChat);
        assertEquals(false, target.eliteMobsEnabled);
        assertEquals(7, target.eliteEveryNights);
        assertEquals(0.3, target.eliteChance);
        assertEquals(false, target.bloodMoonEnabled);
        assertEquals(12, target.bloodMoonEveryNights);
        assertEquals(3.5, target.bloodMoonSpawnMultiplier);
        assertEquals(25, target.bloodMoonMobCap);
        assertEquals(false, target.bloodMoonMobsDontBurn);
        assertEquals(false, target.bossBarEnabled);
        assertEquals(false, target.bossBarOnlyAtNight);
        assertEquals(false, target.soundsEnabled);
        assertEquals(false, target.particlesEnabled);
        assertEquals("de_de", target.language);
        assertEquals(List.of("minecraft:zombie"), target.excludedEntities);
        assertEquals(3, target.commandPermissionLevel);
        // The excluded list must be a defensive copy.
        source.excludedEntities.add("minecraft:skeleton");
        assertEquals(1, target.excludedEntities.size());
    }
}
