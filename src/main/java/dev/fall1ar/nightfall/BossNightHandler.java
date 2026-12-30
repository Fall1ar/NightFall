package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Boss night: every {@code bossNightEveryNights} nights a named mini-boss rises
 * near each overworld player. It has a boss bar, diamond gear, custom health,
 * drops a trophy and grants its killer a small permanent max health bonus.
 * If it is still alive at dawn it vanishes and the night still counts.
 */
public final class BossNightHandler {
    /** Tag put on the boss so other handlers can recognise it. */
    public static final String BOSS_TAG = "nightfall_boss";
    private static final double BASE_HEALTH = 20.0;
    private static final double BOSS_SCALE = 1.6;
    private static final double BOSS_KNOCKBACK_RESISTANCE = 0.5;
    private static final int UPDATE_INTERVAL_TICKS = 10;
    private static final Identifier REWARD_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "boss_reward");

    private record ActiveBoss(Mob boss, ServerBossEvent bar) {
    }

    private static final Map<UUID, ActiveBoss> ACTIVE = new HashMap<>();

    private BossNightHandler() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(BossNightHandler::onDeath);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % UPDATE_INTERVAL_TICKS == 0) {
                tick(server);
            }
        });
    }

    /** Boss health for a night: {@code (20 + curve bonus) * bossHealthMultiplier}. */
    public static double bossHealth(int night, NightfallConfig cfg) {
        return (BASE_HEALTH + DifficultyCurve.hpBonus(night, cfg)) * cfg.bossHealthMultiplier;
    }

    /** Total permanent max health a player has earned from {@code bossKills} kills. */
    public static double bossBonusHealth(int bossKills, NightfallConfig cfg) {
        return Math.min(Math.max(bossKills, 0) * cfg.bossKillBonusHealth, cfg.bossKillBonusHealthCap);
    }

    /** The mob used for the boss, resolved from the validated config value. */
    public static EntityType<? extends Mob> bossType(NightfallConfig cfg) {
        return "minecraft:skeleton".equals(cfg.bossMob) ? EntityTypes.SKELETON : EntityTypes.ZOMBIE;
    }

    /** Spawns one boss near every overworld player when a boss night begins. */
    public static void onNightStart(ServerLevel level, NightfallConfig cfg, int night) {
        if (!cfg.bossNightEnabled || !DifficultyCurve.isBossNight(night, cfg)) {
            return;
        }
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            spawnNear(level, player, cfg, night);
        }
    }

    /** Tries to spawn a boss near one player. */
    public static boolean spawnNear(ServerLevel level, ServerPlayer player, NightfallConfig cfg, int night) {
        BlockPos pos = HostileSpawner.findSpawnPos(level, player);
        if (pos == null) {
            return false;
        }
        Mob boss = bossType(cfg).create(level, EntitySpawnReason.EVENT);
        if (boss == null) {
            return false;
        }
        boss.addTag(BOSS_TAG);
        configure(boss, cfg, night);
        if (!level.addFreshEntity(boss)) {
            return false;
        }
        registerBar(level, boss, cfg);
        if (cfg.soundsEnabled) {
            level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                    SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0f, 0.7f);
        }
        if (cfg.particlesEnabled) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    boss.getX(), boss.getY() + 1.0, boss.getZ(),
                    40, 1.0, 1.2, 1.0, 0.03);
        }
        return true;
    }

    private static void configure(Mob boss, NightfallConfig cfg, int night) {
        String name = Messages.format(PlayerLanguage.serverLanguage(cfg), "nightfall.boss.name");
        boss.setCustomName(Component.literal(name));
        boss.setCustomNameVisible(true);
        double health = bossHealth(night, cfg);
        AttributeInstance maxHealth = boss.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(health);
            boss.setHealth((float) health);
        }
        AttributeInstance damage = boss.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(damage.getBaseValue() + DifficultyCurve.damageBonus(night, cfg));
        }
        AttributeInstance speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(speed.getBaseValue() * DifficultyCurve.speedMultiplier(night, cfg));
        }
        AttributeInstance scale = boss.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(BOSS_SCALE);
        }
        AttributeInstance knockback = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.setBaseValue(BOSS_KNOCKBACK_RESISTANCE);
        }
        boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        boss.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        boss.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        for (EquipmentSlot slot : List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
                EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            boss.setDropChance(slot, 0.0f);
        }
        boss.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        boss.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE, 0, false, false));
        boss.setPersistenceRequired();
    }

    private static void registerBar(ServerLevel level, Mob boss, NightfallConfig cfg) {
        String name = Messages.format(PlayerLanguage.serverLanguage(cfg), "nightfall.boss.name");
        ServerBossEvent bar = new ServerBossEvent(boss.getUUID(), Component.literal(name),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(1.0f);
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            bar.addPlayer(player);
        }
        ACTIVE.put(boss.getUUID(), new ActiveBoss(boss, bar));
    }

    private static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, ActiveBoss>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            ActiveBoss active = iterator.next().getValue();
            Mob boss = active.boss();
            if (boss.isRemoved() || !boss.isAlive()) {
                active.bar().removeAllPlayers();
                active.bar().setVisible(false);
                iterator.remove();
                continue;
            }
            float max = boss.getMaxHealth();
            float progress = max <= 0.0f ? 0.0f : Math.max(0.0f, Math.min(1.0f, boss.getHealth() / max));
            active.bar().setProgress(progress);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                boolean sameLevel = player.level() == boss.level();
                boolean shown = active.bar().getPlayers().contains(player);
                if (sameLevel && !shown) {
                    active.bar().addPlayer(player);
                } else if (!sameLevel && shown) {
                    active.bar().removePlayer(player);
                }
            }
        }
    }

    /** Called at dawn: bosses still alive vanish and their bars are removed. */
    public static void onDawn(ServerLevel level, NightfallConfig cfg) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        List<ActiveBoss> ending = new ArrayList<>();
        for (ActiveBoss active : ACTIVE.values()) {
            if (active.boss().level() == level) {
                ending.add(active);
            }
        }
        if (ending.isEmpty()) {
            return;
        }
        for (ActiveBoss active : ending) {
            ACTIVE.remove(active.boss().getUUID());
            active.bar().removeAllPlayers();
            active.bar().setVisible(false);
            if (!active.boss().isRemoved()) {
                active.boss().discard();
            }
        }
        broadcastBoss(level, cfg, "nightfall.chat.boss_escaped");
    }

    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (!entity.entityTags().contains(BOSS_TAG)) {
            return;
        }
        ActiveBoss active = ACTIVE.remove(entity.getUUID());
        if (active != null) {
            active.bar().removeAllPlayers();
            active.bar().setVisible(false);
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        NightfallConfig cfg = NightfallMod.config();
        entity.spawnAtLocation(level, createTrophy(cfg));
        broadcastBoss(level, cfg, "nightfall.chat.boss_killed");
        if (entity.getKillCredit() instanceof ServerPlayer killer) {
            NightfallState state = NightfallState.get(level.getServer());
            state.incrementBossKills();
            Advancements.award(killer, Advancements.KILL_HERALD);
            double bonus = bossBonusHealth(state.getBossKills(), cfg);
            applyKillerReward(killer, bonus);
            if (bonus > 0.0) {
                String language = PlayerLanguage.of(killer, cfg);
                killer.sendSystemMessage(Component.literal(
                        Messages.format(language, "nightfall.chat.boss_reward", bonus)));
            }
        }
    }

    /** Named, glinted nether star dropped by the boss. */
    public static ItemStack createTrophy(NightfallConfig cfg) {
        ItemStack stack = new ItemStack(Items.NETHER_STAR);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(
                Messages.format(PlayerLanguage.serverLanguage(cfg), "nightfall.boss.trophy")));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    private static void applyKillerReward(ServerPlayer player, double bonus) {
        AttributeInstance instance = player.getAttribute(Attributes.MAX_HEALTH);
        if (instance == null) {
            return;
        }
        instance.addOrReplacePermanentModifier(
                new AttributeModifier(REWARD_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
        if (bonus > 0.0) {
            player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + (float) bonus));
        }
    }

    private static void broadcastBoss(ServerLevel level, NightfallConfig cfg, String key) {
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            String language = PlayerLanguage.of(player, cfg);
            String name = Messages.format(language, "nightfall.boss.name");
            player.sendSystemMessage(Component.literal(Messages.format(language, key, name)));
        }
    }
}
