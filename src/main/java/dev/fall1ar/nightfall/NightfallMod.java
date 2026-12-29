package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.command.NightCommands;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NightfallMod implements ModInitializer {
    public static final String MOD_ID = "nightfall";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        NightfallConfig config = NightfallConfig.load();

        NightEventHandler.register(config);
        MobSpawnHandler.register(config);
        NightCommands.register(config);

        LOGGER.info("Nightfall initialized (enabled={})", config.enabled);
    }
}
