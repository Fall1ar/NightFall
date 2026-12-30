package dev.fall1ar.nightfall.neoforge;

import dev.fall1ar.nightfall.BloodMoonHandler;
import dev.fall1ar.nightfall.BossNightHandler;
import dev.fall1ar.nightfall.LootHandler;
import dev.fall1ar.nightfall.MobSpawnHandler;
import dev.fall1ar.nightfall.ModifierEffects;
import dev.fall1ar.nightfall.NightBossBar;
import dev.fall1ar.nightfall.NightEventHandler;
import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.client.ClientModifierState;
import dev.fall1ar.nightfall.command.NightCommands;
import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * NeoForge entry point. Wires NeoForge events to the loader-agnostic handlers.
 */
@Mod(NightfallMod.MOD_ID)
public final class NeoForgeEntrypoint {
    public NeoForgeEntrypoint(IEventBus modBus) {
        NightfallMod.initialize(FMLPaths.CONFIGDIR.get());
        ModifierEffects.setVisualSender((player, payload) -> {
            if (player.connection.hasChannel(ModifierVisualPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });

        modBus.addListener(RegisterPayloadHandlersEvent.class, event ->
                event.registrar("1").optional().playToClient(ModifierVisualPayload.TYPE, ModifierVisualPayload.CODEC,
                        (payload, context) -> context.enqueueWork(
                                () -> ClientModifierState.set(payload.modifier()))));

        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> {
            MinecraftServer server = event.getServer();
            NightEventHandler.onLevelTick(server.overworld());
            BloodMoonHandler.onServerTick(server);
            BossNightHandler.onServerTick(server);
            ModifierEffects.onServerTick(server);
            NightBossBar.onServerTick(server);
        });
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, event -> {
            if (event.getLevel() instanceof ServerLevel level) {
                MobSpawnHandler.onEntityJoin(event.getEntity(), level, event.loadedFromDisk());
            }
        });
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, event -> {
            BossNightHandler.onDeath(event.getEntity(), event.getSource());
            LootHandler.onDeath(event.getEntity(), event.getSource());
        });
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event ->
                NightCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(CanPlayerSleepEvent.class, event -> {
            ServerPlayer player = event.getEntity();
            if (event.getProblem() == null && player.level() instanceof ServerLevel level
                    && level.dimension() == Level.OVERWORLD) {
                NightEventHandler.onPlayerStartSleeping(player);
            }
        });
    }
}
