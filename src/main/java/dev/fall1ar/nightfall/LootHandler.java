package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Reward scaling: extra XP from hostile kills, bonus loot from elites and a
 * temporary buff for surviving a blood moon. Every part can be turned off in
 * the config.
 */
public final class LootHandler {
    /** Kind of bonus drop an elite can leave behind. */
    public enum EliteDrop {
        /** An enchanted sword, bow or armor piece. */
        ENCHANTED_GEAR,
        /** A small stack of valuables. */
        VALUABLE,
        /** A bottle o' enchanting. */
        EXPERIENCE
    }

    private LootHandler() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(LootHandler::onDeath);
    }

    /** Extra XP fraction for a night (0.05 = +5%), capped. Zero when disabled. */
    public static double xpBonusMultiplier(int night, NightfallConfig cfg) {
        if (!cfg.xpBonusEnabled) {
            return 0.0;
        }
        return Math.min(Math.max(night, 0) * cfg.xpBonusPerNight, cfg.xpBonusCap);
    }

    /** Extra XP points awarded on top of a kill with {@code baseXp} vanilla XP. */
    public static int extraXp(int baseXp, int night, NightfallConfig cfg) {
        if (baseXp <= 0) {
            return 0;
        }
        return (int) Math.round(baseXp * xpBonusMultiplier(night, cfg));
    }

    /** Whether an elite drops bonus loot for the given roll (0..1). */
    public static boolean shouldDropEliteLoot(NightfallConfig cfg, double roll) {
        return cfg.eliteLootEnabled && cfg.eliteLootChance > 0.0 && roll < cfg.eliteLootChance;
    }

    /** Which kind of bonus drop an elite leaves for the given roll (0..1). */
    public static EliteDrop rollEliteDrop(double roll) {
        if (roll < 0.4) {
            return EliteDrop.ENCHANTED_GEAR;
        }
        if (roll < 0.8) {
            return EliteDrop.VALUABLE;
        }
        return EliteDrop.EXPERIENCE;
    }

    private static void onDeath(LivingEntity entity, DamageSource source) {
        NightfallConfig cfg = NightfallMod.config();
        if (!cfg.enabled || !(entity instanceof Enemy)) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        NightfallState state = NightfallState.get(server);
        long clock = server.overworld().getOverworldClockTime();
        int night = state.currentNightNumber(clock);
        if (night <= 0) {
            return;
        }
        Entity killer = entity.getKillCredit();
        if (cfg.xpBonusEnabled && cfg.xpBonusPerNight > 0.0) {
            int extra = extraXp(entity.getExperienceReward(level, killer), night, cfg);
            if (extra > 0) {
                ExperienceOrb.award(level, entity.position(), extra);
            }
        }
        if (entity.entityTags().contains(EliteMobHandler.ELITE_TAG)
                && shouldDropEliteLoot(cfg, level.getRandom().nextDouble())) {
            entity.spawnAtLocation(level, createEliteDrop(level, night, level.getRandom()));
        }
    }

    /** Builds the bonus drop for an elite. */
    public static ItemStack createEliteDrop(ServerLevel level, int night, RandomSource random) {
        return switch (rollEliteDrop(random.nextDouble())) {
            case ENCHANTED_GEAR -> enchantedGear(level, night, random);
            case VALUABLE -> valuables(night, random);
            case EXPERIENCE -> new ItemStack(Items.EXPERIENCE_BOTTLE, 1 + random.nextInt(2));
        };
    }

    private static ItemStack enchantedGear(ServerLevel level, int night, RandomSource random) {
        int tier = EliteMobHandler.tierForNight(night);
        int enchantLevel = night >= 20 ? 2 : 1;
        int pick = random.nextInt(6);
        if (pick == 0) {
            ItemStack stack = new ItemStack(swordForTier(tier));
            stack.enchant(enchantment(level, Enchantments.SHARPNESS), enchantLevel);
            return stack;
        }
        if (pick == 1) {
            ItemStack stack = new ItemStack(Items.BOW);
            stack.enchant(enchantment(level, Enchantments.POWER), enchantLevel);
            return stack;
        }
        ItemStack stack = new ItemStack(armorForTier(tier, pick - 2));
        ResourceKey<Enchantment> enchant = random.nextBoolean() ? Enchantments.PROTECTION : Enchantments.UNBREAKING;
        stack.enchant(enchantment(level, enchant), enchantLevel);
        return stack;
    }

    private static ItemStack valuables(int night, RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> new ItemStack(Items.IRON_INGOT, 2 + random.nextInt(3));
            case 1 -> new ItemStack(Items.GOLD_INGOT, 1 + random.nextInt(3));
            case 2 -> new ItemStack(Items.EMERALD, 1 + random.nextInt(2));
            default -> night >= 20
                    ? new ItemStack(Items.DIAMOND)
                    : new ItemStack(Items.EXPERIENCE_BOTTLE, 2);
        };
    }

    private static Item swordForTier(int tier) {
        return switch (tier) {
            case 2 -> Items.DIAMOND_SWORD;
            case 1 -> Items.IRON_SWORD;
            default -> Items.STONE_SWORD;
        };
    }

    /** {@code piece}: 0 helmet, 1 chestplate, 2 leggings, 3 boots. */
    private static Item armorForTier(int tier, int piece) {
        return switch (piece) {
            case 0 -> switch (tier) {
                case 2 -> Items.DIAMOND_HELMET;
                case 1 -> Items.IRON_HELMET;
                default -> Items.LEATHER_HELMET;
            };
            case 1 -> switch (tier) {
                case 2 -> Items.DIAMOND_CHESTPLATE;
                case 1 -> Items.IRON_CHESTPLATE;
                default -> Items.LEATHER_CHESTPLATE;
            };
            case 2 -> switch (tier) {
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

    private static Holder<Enchantment> enchantment(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    /** Buff and message given to overworld players who survived a blood moon. */
    public static void onBloodMoonSurvived(ServerLevel level, NightfallConfig cfg) {
        if (!cfg.bloodMoonSurvivorBuffEnabled || cfg.bloodMoonSurvivorBuffSeconds <= 0) {
            return;
        }
        int ticks = cfg.bloodMoonSurvivorBuffSeconds * 20;
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 0));
            String language = PlayerLanguage.of(player, cfg);
            player.sendSystemMessage(Component.literal(Messages.format(language,
                    "nightfall.chat.blood_moon_survived", cfg.bloodMoonSurvivorBuffSeconds)));
        }
    }
}
