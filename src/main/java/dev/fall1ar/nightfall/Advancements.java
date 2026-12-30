package dev.fall1ar.nightfall;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Awards Nightfall's data-driven advancements. Their JSON files live in
 * {@code data/nightfall/advancement/} and use the {@code minecraft:impossible}
 * trigger, so they are granted here at the matching gameplay moment.
 */
public final class Advancements {
    public static final Identifier SURVIVE_10_NIGHTS =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "survive_10_nights");
    public static final Identifier SURVIVE_BLOOD_MOON =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "survive_blood_moon");
    public static final Identifier KILL_HERALD =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "kill_herald");
    public static final Identifier REACH_NIGHT_50 =
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "reach_night_50");

    private static final String IMPOSSIBLE_CRITERION = "impossible";

    private Advancements() {
    }

    /** Grants the advancement with the given id to one player, if it exists. */
    public static boolean award(ServerPlayer player, Identifier id) {
        if (player == null) {
            return false;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return false;
        }
        AdvancementHolder holder = server.getAdvancements().get(id);
        if (holder == null) {
            return false;
        }
        return player.getAdvancements().award(holder, IMPOSSIBLE_CRITERION);
    }

    /** Grants the advancement to every player in the given level. */
    public static void awardAll(ServerLevel level, Identifier id) {
        for (ServerPlayer player : level.getPlayers(p -> true)) {
            award(player, id);
        }
    }
}
