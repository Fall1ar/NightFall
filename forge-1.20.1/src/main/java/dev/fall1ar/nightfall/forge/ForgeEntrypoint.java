package dev.fall1ar.nightfall.forge;

import dev.fall1ar.nightfall.BloodMoonHandler;
import dev.fall1ar.nightfall.BossNightHandler;
import dev.fall1ar.nightfall.LootHandler;
import dev.fall1ar.nightfall.MobSpawnHandler;
import dev.fall1ar.nightfall.ModifierEffects;
import dev.fall1ar.nightfall.NightBossBar;
import dev.fall1ar.nightfall.NightEventHandler;
import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.command.NightCommands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Forge 1.20.1 entry point. Wires Forge events to the loader-agnostic handlers.
 * The four behaviours Fabric implements with mixins (sleep blocking, blood-moon
 * sun immunity, darkness spawn light and modifier fog) are implemented here with
 * Forge events instead, so the Forge jar needs no mixin refmap.
 */
@Mod(NightfallMod.MOD_ID)
public final class ForgeEntrypoint {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(NightfallMod.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(PROTOCOL_VERSION::equals)
            .serverAcceptedVersions(PROTOCOL_VERSION::equals)
            .simpleChannel();

    public ForgeEntrypoint() {
        NightfallMod.initialize(FMLPaths.CONFIGDIR.get());
        CHANNEL.messageBuilder(ModifierVisualMessage.class, 0)
                .encoder(ModifierVisualMessage::encode)
                .decoder(ModifierVisualMessage::decode)
                .consumerMainThread(ModifierVisualMessage::handle)
                .add();
        ModifierEffects.setVisualSender((player, payload) -> CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new ModifierVisualMessage(payload.modifier())));
        MinecraftForge.EVENT_BUS.register(this);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientEvents.register();
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        NightCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) {
            NightEventHandler.onLevelTick(level);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        BloodMoonHandler.onServerTick(server);
        BossNightHandler.onServerTick(server);
        ModifierEffects.onServerTick(server);
        NightBossBar.onServerTick(server);
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            MobSpawnHandler.onEntityJoin(event.getEntity(), level, event.loadedFromDisk());
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        BossNightHandler.onDeath(event.getEntity(), event.getSource());
        LootHandler.onDeath(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public void onPlayerSleepInBed(PlayerSleepInBedEvent event) {
        if (event.getResultStatus() != null) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && NightEventHandler.blockSleepOnEventNight(player)) {
            event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        }
    }

    /**
     * Darkness night: natural monster spawn checks only pass at block light 0.
     * This replaces the Fabric {@code Monster.isDarkEnoughToSpawn} mixin.
     */
    @SubscribeEvent
    public void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getResult() != Event.Result.DEFAULT) {
            return;
        }
        if (event.getSpawnType() != MobSpawnType.NATURAL) {
            return;
        }
        if (!ModifierEffects.isDarknessNight(event.getLevel())) {
            return;
        }
        EntityType<?> type = event.getEntityType();
        if (!Monster.class.isAssignableFrom(type.getBaseClass())) {
            return;
        }
        if (event.getLevel().getBrightness(LightLayer.BLOCK, event.getPos()) > 0) {
            event.setResult(Event.Result.DENY);
        }
    }

    /**
     * Same darkness rule for spawner position checks (spawner blocks do not run
     * spawn placement checks).
     */
    @SubscribeEvent
    public void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getResult() != Event.Result.DEFAULT) {
            return;
        }
        if (!(event.getEntity() instanceof Monster)) {
            return;
        }
        if (!ModifierEffects.isDarknessNight(event.getLevel())) {
            return;
        }
        if (event.getLevel().getBrightness(LightLayer.BLOCK, event.getEntity().blockPosition()) > 0) {
            event.setResult(Event.Result.DENY);
        }
    }

    /**
     * Blood-moon tagged mobs ignore sunlight. Forge 1.20.1 has no sun-burn hook,
     * so the attacker-less {@code ON_FIRE} damage (sunburn) is cancelled while it
     * is daytime and the mob can see the sky.
     */
    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.getTags().contains(BloodMoonHandler.BLOOD_MOON_TAG)) {
            return;
        }
        if (!entity.level().isDay() || !entity.level().canSeeSky(entity.blockPosition())) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.ON_FIRE) && source.getEntity() == null && source.getDirectEntity() == null) {
            event.setCanceled(true);
        }
    }
}
