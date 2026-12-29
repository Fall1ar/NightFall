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
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Применяет бонусы сложности к новым враждебным мобам в момент спавна.
 * Уже существующие мобы не меняются.
 */
public final class MobSpawnHandler {
    private static final String PROCESSED_TAG = "nightfall_processed";

    private static final Identifier HEALTH_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "night_health");
    private static final Identifier DAMAGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "night_damage");
    private static final Identifier SPEED_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "night_speed");

    private MobSpawnHandler() {
    }

    public static void register(NightfallConfig config) {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!config.enabled) {
                return;
            }
            if (!(entity instanceof Enemy) || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (entity instanceof EnderDragon || entity instanceof WitherBoss) {
                return;
            }
            // Моб из сохранённого чанка уже существовал — не трогаем.
            if (entity instanceof EntityLoadData loadData && loadData.isLoadedFromDisk()) {
                return;
            }
            if (entity.entityTags().contains(PROCESSED_TAG)) {
                return;
            }
            entity.addTag(PROCESSED_TAG);

            MinecraftServer server = level.getServer();
            NightfallState state = NightfallState.get(server);
            int night = state.currentNightNumber(server.overworld().getOverworldClockTime());
            if (night <= 0) {
                return;
            }

            double hpBonus = DifficultyCurve.hpBonus(night, config);
            double damageBonus = DifficultyCurve.damageBonus(night, config);
            double speedBonus = DifficultyCurve.speedBonus(night, config);

            if (hpBonus > 0.0) {
                applyModifier(living, Attributes.MAX_HEALTH, HEALTH_MODIFIER_ID, hpBonus,
                        AttributeModifier.Operation.ADD_VALUE);
                living.setHealth(living.getMaxHealth());
            }
            if (damageBonus > 0.0) {
                applyModifier(living, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER_ID, damageBonus,
                        AttributeModifier.Operation.ADD_VALUE);
            }
            if (speedBonus > 0.0) {
                applyModifier(living, Attributes.MOVEMENT_SPEED, SPEED_MODIFIER_ID, speedBonus,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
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
