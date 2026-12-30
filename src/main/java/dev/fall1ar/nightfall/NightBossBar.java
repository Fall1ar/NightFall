package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Per-player boss bar showing the current night and how much of the night is left.
 * Each player gets their own bar so the text follows their language.
 */
public final class NightBossBar {
    private static final int UPDATE_INTERVAL_TICKS = 20;
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private NightBossBar() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % UPDATE_INTERVAL_TICKS == 0) {
                tick(server);
            }
        });
    }

    /** Progress through the night: 0 at sunset, 1 at dawn; 1 during the day. */
    public static float progressOf(long clockTime) {
        long time = Math.floorMod(clockTime, NightfallState.DAY_TICKS);
        if (time < NightfallState.SUNSET_TICK) {
            return 1.0f;
        }
        float progress = (time - NightfallState.SUNSET_TICK)
                / (float) (NightfallState.DAY_TICKS - NightfallState.SUNSET_TICK);
        return Math.max(0.0f, Math.min(1.0f, progress));
    }

    private static void tick(MinecraftServer server) {
        NightfallConfig cfg = NightfallMod.config();
        NightfallState state = NightfallState.get(server);
        long clock = server.overworld().getOverworldClockTime();
        boolean isNight = NightfallState.isNightTime(clock);
        int nightNumber = state.currentNightNumber(clock);
        boolean bloodMoon = cfg.bloodMoonEnabled && state.isBloodMoonActive()
                && DifficultyCurve.isBloodMoonNight(nightNumber, cfg);
        boolean elite = !bloodMoon && DifficultyCurve.isEliteNight(nightNumber, cfg);
        NightModifier modifier = NightModifier.forNightOrNull(nightNumber, cfg);

        Set<UUID> online = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID uuid = player.getUUID();
            online.add(uuid);
            boolean overworld = player.level().dimension() == Level.OVERWORLD;
            boolean show = cfg.enabled && cfg.bossBarEnabled && overworld
                    && (!cfg.bossBarOnlyAtNight || isNight);
            ServerBossEvent bar = BARS.get(uuid);
            if (!show) {
                if (bar != null && bar.isVisible()) {
                    bar.setVisible(false);
                }
                continue;
            }
            if (bar == null) {
                UUID barId = UUID.nameUUIDFromBytes(("nightfall:bossbar:" + uuid)
                        .getBytes(StandardCharsets.UTF_8));
                bar = new ServerBossEvent(barId, Component.empty(),
                        BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
                BARS.put(uuid, bar);
            }
            String language = PlayerLanguage.of(player, cfg);
            String key = bloodMoon ? "nightfall.bossbar.blood_moon"
                    : elite ? "nightfall.bossbar.elite"
                    : "nightfall.bossbar.night";
            String title = Messages.format(language, key, nightNumber);
            if (modifier != null) {
                title = Messages.format(language, "nightfall.bossbar.with_modifier", title,
                        Messages.format(language, modifier.translationKey()));
            }
            bar.setName(Component.literal(title));
            bar.setColor(bloodMoon ? BossEvent.BossBarColor.RED
                    : elite ? BossEvent.BossBarColor.YELLOW
                    : BossEvent.BossBarColor.PURPLE);
            bar.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
            bar.setProgress(progressOf(clock));
            if (!bar.getPlayers().contains(player)) {
                bar.addPlayer(player);
            }
            if (!bar.isVisible()) {
                bar.setVisible(true);
            }
        }
        BARS.entrySet().removeIf(entry -> {
            if (online.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().removeAllPlayers();
            entry.getValue().setVisible(false);
            return true;
        });
    }
}
