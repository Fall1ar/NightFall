package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.command.NightCommands;
import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NightfallMod implements ModInitializer {
    public static final String MOD_ID = "nightfall";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static volatile NightfallConfig config = new NightfallConfig();

    /** Current configuration. Handlers read this on every event so /nightreload applies instantly. */
    public static NightfallConfig config() {
        return config;
    }

    /** Reloads {@code config/nightfall.json} from disk and applies it in place. */
    public static NightfallConfig reloadConfig() {
        NightfallConfig loaded = NightfallConfig.load();
        NightfallConfig current = config;
        current.copyFrom(loaded);
        return current;
    }

    @Override
    public void onInitialize() {
        config = NightfallConfig.load();
        PayloadTypeRegistry.clientboundPlay().register(ModifierVisualPayload.TYPE, ModifierVisualPayload.CODEC);
        NightEventHandler.register();
        MobSpawnHandler.register();
        BloodMoonHandler.register();
        BossNightHandler.register();
        LootHandler.register();
        ModifierEffects.register();
        NightBossBar.register();
        NightCommands.register();
        LOGGER.info("Nightfall initialized (enabled={}, languages={})", config.enabled, Messages.languageCount());
    }
}
