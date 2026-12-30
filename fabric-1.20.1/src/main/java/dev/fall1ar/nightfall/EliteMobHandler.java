package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Turns a freshly spawned hostile mob into an elite: armor, a weapon, a potion
 * effect, a nameplate and a short particle/sound cue.
 */
public final class EliteMobHandler {
    public static final String ELITE_TAG = "nightfall_elite";

    private EliteMobHandler() {
    }

    /** Armor/weapon tier for a night: 0 = leather &amp; stone, 1 = iron, 2 = diamond. */
    public static int tierForNight(int night) {
        if (night >= 30) {
            return 2;
        }
        if (night >= 15) {
            return 1;
        }
        return 0;
    }

    /** Elite chance for a night, including the {@code armored} modifier multiplier. */
    public static double eliteChance(int night, NightfallConfig cfg, NightModifier modifier) {
        double chance = cfg.eliteChance;
        if (modifier == NightModifier.ARMORED) {
            chance = chance * cfg.armoredEliteMultiplier;
        }
        return Math.max(0.0, Math.min(1.0, chance));
    }

    /** Pure elite roll check without a night modifier, also used by unit tests. */
    public static boolean shouldMakeElite(int night, NightfallConfig cfg, double roll) {
        return shouldMakeElite(night, cfg, roll, null);
    }

    /**
     * Elite roll including the active night modifier. Elites normally only spawn
     * on elite nights; an {@code armored} night also gives every other night a
     * base elite chance, so there are always more elites than usual.
     */
    public static boolean shouldMakeElite(int night, NightfallConfig cfg, double roll, NightModifier modifier) {
        if (!cfg.eliteMobsEnabled) {
            return false;
        }
        if (DifficultyCurve.isEliteNight(night, cfg)) {
            return roll < eliteChance(night, cfg, modifier);
        }
        return modifier == NightModifier.ARMORED && roll < cfg.eliteChance;
    }

    public static void makeElite(LivingEntity living, int night, NightfallConfig cfg, ServerLevel level) {
        int tier = tierForNight(night);
        living.addTag(ELITE_TAG);
        if (living instanceof Mob mob) {
            applyArmor(mob, tier);
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weaponForTier(tier)));
            String prefix = Messages.format(PlayerLanguage.serverLanguage(cfg), "nightfall.elite.prefix");
            mob.setCustomName(Component.literal(prefix).append(mob.getType().getDescription()));
            mob.setCustomNameVisible(true);
            applyEffect(mob, tier, level.getRandom());
        }
        if (cfg.particlesEnabled) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    living.getX(), living.getY() + 1.0, living.getZ(),
                    16, 0.4, 0.6, 0.4, 0.02);
        }
        if (cfg.soundsEnabled) {
            level.playSound(null, living.getX(), living.getY(), living.getZ(),
                    SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.7f, 1.1f);
        }
    }

    private static void applyArmor(Mob mob, int tier) {
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(armorForTier(tier, EquipmentSlot.HEAD)));
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(armorForTier(tier, EquipmentSlot.CHEST)));
        mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(armorForTier(tier, EquipmentSlot.LEGS)));
        mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(armorForTier(tier, EquipmentSlot.FEET)));
    }

    private static Item armorForTier(int tier, EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> switch (tier) {
                case 2 -> Items.DIAMOND_HELMET;
                case 1 -> Items.IRON_HELMET;
                default -> Items.LEATHER_HELMET;
            };
            case CHEST -> switch (tier) {
                case 2 -> Items.DIAMOND_CHESTPLATE;
                case 1 -> Items.IRON_CHESTPLATE;
                default -> Items.LEATHER_CHESTPLATE;
            };
            case LEGS -> switch (tier) {
                case 2 -> Items.DIAMOND_LEGGINGS;
                case 1 -> Items.IRON_LEGGINGS;
                default -> Items.LEATHER_LEGGINGS;
            };
            default -> switch (tier) {
                case 2 -> Items.DIAMOND_BOOTS;
                case 1 -> Items.IRON_BOOTS;
                default -> Items.LEATHER_BOOTS;
            };
        };
    }

    private static Item weaponForTier(int tier) {
        return switch (tier) {
            case 2 -> Items.DIAMOND_SWORD;
            case 1 -> Items.IRON_SWORD;
            default -> Items.STONE_SWORD;
        };
    }

    private static void applyEffect(Mob mob, int tier, RandomSource random) {
        switch (random.nextInt(3)) {
            case 0 -> mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, tier >= 2 ? 1 : 0));
            case 1 -> mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 12000, 0));
            default -> mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200 + tier * 100, tier >= 1 ? 1 : 0));
        }
    }
}
