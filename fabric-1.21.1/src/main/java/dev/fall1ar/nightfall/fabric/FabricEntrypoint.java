package dev.fall1ar.nightfall.fabric;

import dev.fall1ar.nightfall.BloodMoonHandler;
import dev.fall1ar.nightfall.BossNightHandler;
import dev.fall1ar.nightfall.LootHandler;
import dev.fall1ar.nightfall.MobSpawnHandler;
import dev.fall1ar.nightfall.ModifierEffects;
import dev.fall1ar.nightfall.NightBossBar;
import dev.fall1ar.nightfall.NightEventHandler;
import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.command.NightCommands;
import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fabric entry point. Wires Fabric API events to the loader-agnostic handlers.
 */
public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        NightfallMod.initialize(FabricLoader.getInstance().getConfigDir());
        PayloadTypeRegistry.playS2C().register(ModifierVisualPayload.TYPE, ModifierVisualPayload.CODEC);
        ModifierEffects.setVisualSender((player, payload) -> ServerPlayNetworking.send(player, payload));

        ServerTickEvents.END_WORLD_TICK.register(NightEventHandler::onLevelTick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            BloodMoonHandler.onServerTick(server);
            BossNightHandler.onServerTick(server);
            ModifierEffects.onServerTick(server);
            NightBossBar.onServerTick(server);
        });
        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayer player) {
                NightEventHandler.onPlayerStartSleeping(player);
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (level instanceof ServerLevel serverLevel) {
                // Fabric API 1.21.1 has no EntityLoadData flag. Entities loaded
                // from a saved chunk already have a non-zero age; freshly
                // spawned mobs start at tick 0.
                boolean loadedFromDisk = entity.tickCount > 0;
                MobSpawnHandler.onEntityJoin(entity, serverLevel, loadedFromDisk);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            BossNightHandler.onDeath(entity, source);
            LootHandler.onDeath(entity, source);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                NightCommands.register(dispatcher));
    }
}
