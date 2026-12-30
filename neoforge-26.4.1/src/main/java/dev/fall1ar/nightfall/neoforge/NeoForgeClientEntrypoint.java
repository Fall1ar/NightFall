package dev.fall1ar.nightfall.neoforge;

import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.client.ClientModifierState;
import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * Client-only listener. It only receives the active night modifier so the fog
 * and darkness visuals can be drawn; the mod works on a server without it.
 */
@EventBusSubscriber(modid = NightfallMod.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeClientEntrypoint {
    private NeoForgeClientEntrypoint() {
    }

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(ModifierVisualPayload.TYPE, (payload, context) ->
                ClientModifierState.set(payload.modifier()));
    }
}
