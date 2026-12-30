package dev.fall1ar.nightfall.network;

import dev.fall1ar.nightfall.NightfallMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: which night modifier is active right now ({@code ""} for
 * none). Clients without Nightfall ignore the packet, so the mod still works
 * server-side only; the fog and darkness visuals simply need the mod installed
 * on the client as well.
 */
public record ModifierVisualPayload(String modifier) implements CustomPacketPayload {
    public static final Type<ModifierVisualPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(NightfallMod.MOD_ID, "modifier_visual"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ModifierVisualPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ModifierVisualPayload::modifier,
                    ModifierVisualPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
