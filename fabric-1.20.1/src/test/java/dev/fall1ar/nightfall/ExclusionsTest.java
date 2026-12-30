package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExclusionsTest {
    @Test
    void defaultsExcludeBossesById() {
        NightfallConfig cfg = new NightfallConfig();
        assertTrue(Exclusions.isExcludedId("minecraft:ender_dragon", cfg.excludedEntities));
        assertTrue(Exclusions.isExcludedId("minecraft:wither", cfg.excludedEntities));
        assertFalse(Exclusions.isExcludedId("minecraft:zombie", cfg.excludedEntities));
    }

    @Test
    void matchingIsCaseInsensitive() {
        List<String> excluded = List.of("modid:custom_boss");
        assertTrue(Exclusions.isExcludedId("MODID:Custom_Boss", excluded));
        assertTrue(Exclusions.isExcludedId("modid:custom_boss", excluded));
        assertFalse(Exclusions.isExcludedId("modid:custom_boss_2", excluded));
    }

    @Test
    void nullAndEmptyInputsAreSafe() {
        assertFalse(Exclusions.isExcludedId(null, List.of("minecraft:wither")));
        assertFalse(Exclusions.isExcludedId("minecraft:wither", null));
        assertFalse(Exclusions.isExcludedId("minecraft:wither", List.of()));
    }
}
