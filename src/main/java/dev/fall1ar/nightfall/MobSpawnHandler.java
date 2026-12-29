package dev.fall1ar.nightfall;

import net.fabricmc.fabric.api.event.lifecycle.v1.EntityLoadData;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Applies difficulty bonuses to new hostile mobs at spawn time.
 * Mobs already saved in a chunk are left untouched.
 */
public final class MobSpawnHandler {
    private static final String PROCESSED_TAG = "nightfall_processed";
    private static final Identifier HEALTH_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "night_health");
    private static final Identifier DAMAGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "night_damage");
    private static final Identifier SPEED_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "night_speed");
    private static final Identifier SWIFT_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "modifier_swift");

    private MobSpawnHandler() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            NightfallConfig cfg = NightfallMod.config();
            if (!cfg.enabled) {
                return;
            }
            if (!(entity instanceof Enemy) || !(entity instanceof LivingEntity living)) {
                return;
            }
            // A mob from a saved chunk already existed — leave it alone.
            if (entity instanceof EntityLoadData loadData && loadData.isLoadedFromDisk()) {
                return;
            }
            if (entity.entityTags().contains(PROCESSED_TAG)) {
                return;
            }
            // Bosses set up their own stats and gear.
            if (entity.entityTags().contains(BossNightHandler.BOSS_TAG)) {
                return;
            }
            entity.addTag(PROCESSED_TAG);
            if (Exclusions.isExcluded(entity, cfg)) {
                return;
            }
            MinecraftServer server = level.getServer();
            NightfallState state = NightfallState.get(server);
            long clock = server.overworld().getOverworldClockTime();
            int night = state.currentNightNumber(clock);
            if (night <= 0) {
                return;
            }
            NightModifier modifier = NightModifier.forNightOrNull(night, cfg);
            double hpBonus = DifficultyCurve.hpBonus(night, cfg);
            double damageBonus = DifficultyCurve.damageBonus(night, cfg);
            double speedBonus = DifficultyCurve.speedBonus(night, cfg);
            if (hpBonus > 0.0) {
                applyModifier(living, Attributes.MAX_HEALTH, HEALTH_MODIFIER_ID, hpBonus,
                        AttributeModifier.Operation.ADD_VALUE);
            }
            if (damageBonus > 0.0) {
                applyModifier(living, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER_ID, damageBonus,
                        AttributeModifier.Operation.ADD_VALUE);
            }
            if (speedBonus > 0.0) {
                applyModifier(living, Attributes.MOVEMENT_SPEED, SPEED_MODIFIER_ID, speedBonus,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            }
            if (modifier == NightModifier.SWIFT && cfg.swiftSpeedBonus > 0.0) {
                applyModifier(living, Attributes.MOVEMENT_SPEED, SWIFT_MODIFIER_ID, cfg.swiftSpeedBonus,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            }
            if (cfg.bloodMoonMobsDontBurn && state.isBloodMoonActive()
                    && DifficultyCurve.isBloodMoonNight(night, cfg)) {
                entity.addTag(BloodMoonHandler.BLOOD_MOON_TAG);
            }
            if (EliteMobHandler.shouldMakeElite(night, cfg, level.getRandom().nextDouble(), modifier)) {
                EliteMobHandler.makeElite(living, night, cfg, level);
            }
            if (hpBonus > 0.0) {
                living.setHealth(living.getMaxHealth());
            }
        });
    }

    private static void applyModifier(LivingEntity entity, Holder<Attribute> attribute, Identifier id,
                                      double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
    }
}
