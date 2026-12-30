package dev.fall1ar.nightfall.network;

import dev.fall1ar.nightfall.NightfallMod;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: which night modifier is active right now ({@code ""} for
 * none). Clients without Nightfall ignore the packet, so the mod still works
 * server-side only; the fog and darkness visuals simply need the mod installed
 * on the client as well.
 *
 * <p>On 1.20.1 there is no {@code CustomPacketPayload}; each loader sends the
 * modifier string over its own channel with this id ({@code nightfall:modifier_visual}).
 */
public record ModifierVisualPayload(String modifier) {
    public static final ResourceLocation ID =
            new ResourceLocation(NightfallMod.MOD_ID, "modifier_visual");
}
