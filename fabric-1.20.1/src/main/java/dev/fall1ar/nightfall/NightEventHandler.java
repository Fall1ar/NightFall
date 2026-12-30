package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Tracks the time of day in the overworld: announces sunset and the night's
 * modifier, starts blood moons and counts a survived night at dawn.
 */
public final class NightEventHandler {
    private NightEventHandler() {
    }

    /** Called every server tick for each level; only the overworld is processed. */
    public static void onLevelTick(ServerLevel level) {
        if (!NightfallMod.config().enabled) {
            return;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        tickOverworld(level);
    }

    /** Remembers that a player started sleeping this night — needed for countOnlyWhenSleeping. */
    public static void onPlayerStartSleeping(ServerPlayer player) {
        NightfallConfig cfg = NightfallMod.config();
        if (!cfg.enabled) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (!NightfallState.isNightTime(level.getDayTime())) {
            return;
        }
        NightfallState state = NightfallState.get(level.getServer());
        if (!state.hasSleptThisNight()) {
            state.setSleptThisNight(true);
        }
    }

    /**
     * Returns {@code true} and tells the player why when sleeping must be refused
     * on a blood moon or boss night. Shared by the Fabric and Forge hooks.
     */
    public static boolean blockSleepOnEventNight(ServerPlayer player) {
        NightfallConfig cfg = NightfallMod.config();
        if (!cfg.enabled || !cfg.preventSleepOnEventNights) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        long clockTime = level.getDayTime();
        if (!NightfallState.isNightTime(clockTime)) {
            return false;
        }
        NightfallState worldState = NightfallState.get(level.getServer());
        int nightNumber = worldState.getNight() + 1;
        boolean bloodMoon = DifficultyCurve.isBloodMoonNight(nightNumber, cfg);
        boolean bossNight = DifficultyCurve.isBossNight(nightNumber, cfg);
        if (!bloodMoon && !bossNight) {
            return false;
        }
        String key = bloodMoon ? "nightfall.sleep.blocked.blood_moon" : "nightfall.sleep.blocked.boss";
        String language = PlayerLanguage.of(player, cfg);
        player.sendSystemMessage(Component.literal(Messages.format(language, key)));
        return true;
    }
    private static void tickOverworld(ServerLevel level) {
        NightfallConfig cfg = NightfallMod.config();
        MinecraftServer server = level.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = level.getDayTime();
        long day = NightfallState.dayIndex(clockTime);
        boolean isNight = NightfallState.isNightTime(clockTime);
        if (!isNight) {
            // Dawn of a new day. day == 0 is a fresh world where no night has passed yet.
            if (day > 0 && day > state.getLastProcessedDay()) {
                BossNightHandler.onDawn(level, cfg);
                boolean survived = !cfg.countOnlyWhenSleeping || state.hasSleptThisNight();
                if (survived && state.isBloodMoonActive()
                        && DifficultyCurve.isBloodMoonNight(state.getNight() + 1, cfg)) {
                    LootHandler.onBloodMoonSurvived(level, cfg);
                    Advancements.awardAll(level, Advancements.SURVIVE_BLOOD_MOON);
                }
                if (survived) {
                    boolean newRecord = state.incrementNight();
                    int survivedNights = state.getNight();
                    if (survivedNights >= 10) {
                        Advancements.awardAll(level, Advancements.SURVIVE_10_NIGHTS);
                    }
                    if (survivedNights >= 50) {
                        Advancements.awardAll(level, Advancements.REACH_NIGHT_50);
                    }
                    if (newRecord && state.getBestNight() > 1 && cfg.announceInChat) {
                        broadcast(level, cfg, "nightfall.chat.new_record", state.getBestNight());
                    }
                }
                state.setLastProcessedDay(day);
                state.setSleptThisNight(false);
                state.setBloodMoonActive(false);
                state.setDirty();
            }
            return;
        }
        // Sunset: announce the upcoming night once per game day.
        if (state.getLastAnnouncedDay() != day) {
            state.setLastAnnouncedDay(day);
            state.setSleptThisNight(false);
            int nightNumber = state.getNight() + 1;
            boolean bloodMoon = DifficultyCurve.isBloodMoonNight(nightNumber, cfg);
            boolean elite = DifficultyCurve.isEliteNight(nightNumber, cfg);
            boolean bossNight = DifficultyCurve.isBossNight(nightNumber, cfg);
            NightModifier modifier = NightModifier.forNightOrNull(nightNumber, cfg);
            state.setBloodMoonActive(bloodMoon);
            state.setDirty();
            if (bloodMoon) {
                BloodMoonHandler.onStart(level, cfg);
            }
            if (bossNight) {
                BossNightHandler.onNightStart(level, cfg, nightNumber);
            }
            if (cfg.announceInChat) {
                String key;
                if (bloodMoon) {
                    key = "nightfall.chat.blood_moon";
                } else if (elite) {
                    key = "nightfall.chat.elite";
                } else {
                    key = "nightfall.chat.night";
                }
                broadcast(level, cfg, key, nightNumber);
                if (modifier != null) {
                    broadcastModifier(level, cfg, modifier);
                }
                if (bossNight) {
                    broadcastBossNight(level, cfg);
                }
                if (!bloodMoon && DifficultyCurve.isBloodMoonNight(nightNumber + 1, cfg)) {
                    broadcast(level, cfg, "nightfall.chat.blood_moon_tomorrow");
                }
                if (!bossNight && DifficultyCurve.isBossNight(nightNumber + 1, cfg)) {
                    broadcast(level, cfg, "nightfall.chat.boss_night_tomorrow");
                }
            }
        }
    }

    private static void broadcast(ServerLevel level, NightfallConfig cfg, String key, Object... args) {
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            String language = PlayerLanguage.of(player, cfg);
            player.sendSystemMessage(Component.literal(Messages.format(language, key, args)));
        }
    }

    private static void broadcastBossNight(ServerLevel level, NightfallConfig cfg) {
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            String language = PlayerLanguage.of(player, cfg);
            String name = Messages.format(language, "nightfall.boss.name");
            player.sendSystemMessage(Component.literal(
                    Messages.format(language, "nightfall.chat.boss_night", name)));
        }
    }

    private static void broadcastModifier(ServerLevel level, NightfallConfig cfg, NightModifier modifier) {
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            String language = PlayerLanguage.of(player, cfg);
            String name = Messages.format(language, modifier.translationKey());
            player.sendSystemMessage(Component.literal(
                    Messages.format(language, "nightfall.chat.modifier", name)));
        }
    }
}
