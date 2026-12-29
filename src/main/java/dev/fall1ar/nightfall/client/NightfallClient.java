package dev.fall1ar.nightfall.client;

import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Optional client entrypoint. It only receives the active night modifier so the
 * fog and darkness visuals can be drawn; the mod works on a server without it.
 */
public final class NightfallClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ModifierVisualPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ClientModifierState.set(payload.modifier())));
    }
}
