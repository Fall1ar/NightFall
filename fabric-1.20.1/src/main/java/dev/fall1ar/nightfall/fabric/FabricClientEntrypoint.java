package dev.fall1ar.nightfall.fabric;

import dev.fall1ar.nightfall.client.ClientModifierState;
import dev.fall1ar.nightfall.network.ModifierVisualPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Optional client entrypoint. It only receives the active night modifier so the
 * fog and darkness visuals can be drawn; the mod works on a server without it.
 */
public final class FabricClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ModifierVisualPayload.ID, (client, handler, buf, responseSender) -> {
            String modifier = buf.readUtf();
            client.execute(() -> ClientModifierState.set(modifier));
        });
    }
}
