package dev.fall1ar.nightfall.forge;

import dev.fall1ar.nightfall.client.ClientModifierState;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client-only visual for the {@code fog} and {@code darkness} night modifiers,
 * applied through Forge's viewport fog event. Only registered on the client;
 * a vanilla client simply does not see the fog.
 */
public final class ForgeClientEvents {
    private ForgeClientEvents() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(ForgeClientEvents.class);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (ClientModifierState.isFog()) {
            event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), 2.0f));
            event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), 20.0f));
            event.setCanceled(true);
        } else if (ClientModifierState.isDarkness()) {
            event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), 48.0f));
            event.setCanceled(true);
        }
    }
}
