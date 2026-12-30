package dev.fall1ar.nightfall;

import net.minecraft.SharedConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BloodMoonHandlerTest {
    @BeforeAll
    static void bootstrapRegistries() {
        // 1.20.1 builds its built-in registries eagerly and requires the game
        // bootstrap before any ResourceKey or registry lookup can run.
        SharedConstants.tryDetectVersion();
        try {
            Bootstrap.bootStrap();
        } catch (LinkageError | RuntimeException e) {
            // Forge patches Bootstrap.bootStrap() to start its network handshake at
            // the very end, which needs the full game launch and fails in a plain
            // JUnit JVM. By that point the vanilla registries are already
            // bootstrapped; only rethrow if they really are not.
            if (BuiltInRegistries.ENTITY_TYPE.size() == 0) {
                throw e;
            }
        }
    }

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

    @Test
    void defaultConfigUsesTheDefaultSpawnList() {
        NightfallConfig cfg = new NightfallConfig();
        assertEquals(List.of("minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:creeper"),
                cfg.bloodMoonMobs);
        assertEquals(cfg.bloodMoonMobs, BloodMoonHandler.effectiveSpawnIds(cfg));
    }

    @Test
    void spawnListIsTrimmedLowercasedAndDeduplicated() {
        List<String> cleaned = BloodMoonHandler.normalizeSpawnList(
                Arrays.asList("  Minecraft:Husk ", "minecraft:husk", "", null, "minecraft:STRAY"));
        assertEquals(List.of("minecraft:husk", "minecraft:stray"), cleaned);
    }

    @Test
    void emptyOrNullSpawnListFallsBackToDefaults() {
        assertEquals(BloodMoonHandler.DEFAULT_SPAWN_IDS, BloodMoonHandler.normalizeSpawnList(null));
        assertEquals(BloodMoonHandler.DEFAULT_SPAWN_IDS, BloodMoonHandler.normalizeSpawnList(List.of()));
        assertEquals(BloodMoonHandler.DEFAULT_SPAWN_IDS,
                BloodMoonHandler.normalizeSpawnList(Arrays.asList("", "   ", null)));
    }

    @Test
    void excludedEntitiesAreSkippedFromSpawns() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.bloodMoonMobs = List.of("minecraft:zombie", "minecraft:husk", "minecraft:wither");
        cfg.excludedEntities = List.of("minecraft:zombie", "minecraft:ENDER_DRAGON");
        // zombie and the wither (always excluded boss) are dropped, husk stays
        assertEquals(List.of("minecraft:husk"), BloodMoonHandler.effectiveSpawnIds(cfg));
    }

    @Test
    void fullyExcludedListFallsBackToNonExcludedDefaults() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.bloodMoonMobs = List.of("minecraft:zombie");
        cfg.excludedEntities = List.of("minecraft:zombie");
        assertEquals(List.of("minecraft:skeleton", "minecraft:spider", "minecraft:creeper"),
                BloodMoonHandler.effectiveSpawnIds(cfg));
    }

    @Test
    void configValidationCleansTheSpawnList() {
        NightfallConfig cfg = new NightfallConfig();
        cfg.bloodMoonMobs = Arrays.asList(" Minecraft:Husk ", "minecraft:husk", " ");
        cfg.validate();
        assertEquals(List.of("minecraft:husk"), cfg.bloodMoonMobs);
        cfg.bloodMoonMobs = List.of();
        cfg.validate();
        assertEquals(BloodMoonHandler.DEFAULT_SPAWN_IDS, cfg.bloodMoonMobs);
    }

    @Test
    void copyFromCopiesTheSpawnListIndependently() {
        NightfallConfig source = new NightfallConfig();
        NightfallConfig target = new NightfallConfig();
        target.copyFrom(source);
        target.bloodMoonMobs.add("minecraft:husk");
        assertEquals(4, source.bloodMoonMobs.size());
    }

    @Test
    void bloodMoonsOnlyApplyToTheOverworld() {
        // Level's static initialiser needs the game bootstrap, so the dimension
        // keys are built directly instead of using Level.OVERWORLD and friends.
        ResourceKey<Registry<Level>> dimension = ResourceKey.createRegistryKey(
                new ResourceLocation("minecraft", "dimension"));
        ResourceKey<Level> overworld = ResourceKey.create(dimension,
                new ResourceLocation("minecraft", "overworld"));
        ResourceKey<Level> nether = ResourceKey.create(dimension,
                new ResourceLocation("minecraft", "the_nether"));
        ResourceKey<Level> end = ResourceKey.create(dimension,
                new ResourceLocation("minecraft", "the_end"));
        ResourceKey<Level> custom = ResourceKey.create(dimension,
                new ResourceLocation("mymod", "custom_dimension"));
        assertTrue(BloodMoonHandler.appliesTo(overworld));
        assertFalse(BloodMoonHandler.appliesTo(nether));
        assertFalse(BloodMoonHandler.appliesTo(end));
        assertFalse(BloodMoonHandler.appliesTo(custom));
        assertFalse(BloodMoonHandler.appliesTo(null));

        assertTrue(BloodMoonHandler.appliesToId("minecraft:overworld"));
        assertFalse(BloodMoonHandler.appliesToId("minecraft:the_nether"));
        assertFalse(BloodMoonHandler.appliesToId("minecraft:the_end"));
        assertFalse(BloodMoonHandler.appliesToId("mymod:custom_dimension"));
        assertFalse(BloodMoonHandler.appliesToId(null));
    }
}
