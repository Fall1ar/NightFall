package dev.fall1ar.nightfall;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Следит за временем суток в обычном мире: объявляет закат и засчитывает
 * пережитую ночь на рассвете.
 */
public final class NightEventHandler {
    private NightEventHandler() {
    }

    public static void register(NightfallConfig config) {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (!config.enabled) {
                return;
            }
            if (level.dimension() != Level.OVERWORLD) {
                return;
            }
            tickOverworld(level, config);
        });

        // Запоминаем, что ночью хотя бы один игрок спал — нужно для
        // countOnlyWhenSleeping.
        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (!config.enabled || !(entity instanceof ServerPlayer)) {
                return;
            }
            if (!(entity.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
                return;
            }
            if (!NightfallState.isNightTime(level.getOverworldClockTime())) {
                return;
            }
            NightfallState state = NightfallState.get(level.getServer());
            if (!state.hasSleptThisNight()) {
                state.setSleptThisNight(true);
            }
        });
    }

    private static void tickOverworld(ServerLevel level, NightfallConfig config) {
        MinecraftServer server = level.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = level.getOverworldClockTime();
        long day = NightfallState.dayIndex(clockTime);
        boolean isNight = NightfallState.isNightTime(clockTime);

        if (!isNight) {
            // Рассвет нового дня. day == 0 — старт нового мира, ночь ещё не шла.
            if (day > 0 && day > state.getLastProcessedDay()) {
                boolean survived = !config.countOnlyWhenSleeping || state.hasSleptThisNight();
                if (survived) {
                    state.incrementNight();
                }
                state.setLastProcessedDay(day);
                state.setSleptThisNight(false);
                state.setBloodMoonActive(false);
                state.setDirty();
            }
            return;
        }

        // Закат: объявляем номер наступающей ночи один раз за игровой день.
        if (state.getLastAnnouncedDay() != day) {
            state.setLastAnnouncedDay(day);
            state.setSleptThisNight(false);
            int nightNumber = state.getNight() + 1;
            state.setDirty();
            if (config.announceInChat) {
                broadcast(server, String.format("Ночь %d. Мобы стали сильнее.", nightNumber));
            }
        }
    }

    private static void broadcast(MinecraftServer server, String message) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
    }
}
