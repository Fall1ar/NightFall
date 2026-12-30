package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Loader-agnostic mod core: holds the configuration and initialises the shared
 * state. Each loader entry point sets the config directory and registers the
 * platform events that call into the handlers.
 */
public final class NightfallMod {
    public static final String MOD_ID = "nightfall";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static volatile NightfallConfig config = new NightfallConfig();

    private NightfallMod() {
    }

    /** Current configuration. Handlers read this on every event so /nightreload applies instantly. */
    public static NightfallConfig config() {
        return config;
    }

    /** Loads the configuration from {@code configDir/nightfall.json}. */
    public static void initialize(Path configDir) {
        NightfallConfig.setConfigDirectory(configDir);
        config = NightfallConfig.load();
        LOGGER.info("Nightfall initialized (enabled={}, languages={})", config.enabled, Messages.languageCount());
    }

    /** Reloads {@code config/nightfall.json} from disk and applies it in place. */
    public static NightfallConfig reloadConfig() {
        NightfallConfig loaded = NightfallConfig.load();
        NightfallConfig current = config;
        current.copyFrom(loaded);
        return current;
    }
}
