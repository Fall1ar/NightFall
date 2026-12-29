package dev.fall1ar.nightfall.i18n;

import dev.fall1ar.nightfall.NightfallConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/**
 * Chooses the message language for a player or command source.
 * {@code language = "auto"} follows the player's Minecraft language setting.
 */
public final class PlayerLanguage {
    private PlayerLanguage() {
    }

    public static String of(ServerPlayer player, NightfallConfig config) {
        String forced = forcedLanguage(config);
        if (forced != null) {
            return forced;
        }
        if (player != null && player.clientInformation() != null) {
            return Messages.resolveLanguage(player.clientInformation().language());
        }
        return Messages.FALLBACK_LANGUAGE;
    }

    public static String forSource(CommandSourceStack source, NightfallConfig config) {
        ServerPlayer player = source.getPlayer();
        if (player != null) {
            return of(player, config);
        }
        return serverLanguage(config);
    }

    /** Language used for server-side text such as entity nameplates and console output. */
    public static String serverLanguage(NightfallConfig config) {
        String forced = forcedLanguage(config);
        return forced != null ? forced : Messages.FALLBACK_LANGUAGE;
    }

    private static String forcedLanguage(NightfallConfig config) {
        if (config == null || config.language == null || config.language.isBlank()
                || config.language.equalsIgnoreCase("auto")) {
            return null;
        }
        return Messages.resolveLanguage(config.language);
    }
}
