package dev.fall1ar.nightfall.forge;

import dev.fall1ar.nightfall.client.ClientModifierState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Forge counterpart of the Fabric {@code nightfall:modifier_visual} packet:
 * carries the active night modifier id to the client for fog and darkness.
 */
public record ModifierVisualMessage(String modifier) {
    public ModifierVisualMessage {
        if (modifier == null) {
            modifier = "";
        }
    }

    public static void encode(ModifierVisualMessage message, FriendlyByteBuf buf) {
        buf.writeUtf(message.modifier());
    }

    public static ModifierVisualMessage decode(FriendlyByteBuf buf) {
        return new ModifierVisualMessage(buf.readUtf());
    }

    public static void handle(ModifierVisualMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientModifierState.set(message.modifier()));
        context.setPacketHandled(true);
    }
}
