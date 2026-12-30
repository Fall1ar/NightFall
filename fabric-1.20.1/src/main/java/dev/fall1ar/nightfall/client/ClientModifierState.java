package dev.fall1ar.nightfall.client;

import dev.fall1ar.nightfall.NightModifier;

/** Client-side copy of the active night modifier, filled from the server packet. */
public final class ClientModifierState {
    private static volatile NightModifier active;

    private ClientModifierState() {
    }

    public static void set(String modifierId) {
        active = modifierId == null || modifierId.isEmpty()
                ? null
                : NightModifier.byId(modifierId).orElse(null);
    }

    public static NightModifier active() {
        return active;
    }

    public static boolean isFog() {
        return active == NightModifier.FOG;
    }

    public static boolean isDarkness() {
        return active == NightModifier.DARKNESS;
    }
}
