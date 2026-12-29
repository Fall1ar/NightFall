package dev.fall1ar.nightfall.mixin.client;

import dev.fall1ar.nightfall.client.ClientModifierState;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-only visual for the {@code fog} and {@code darkness} night modifiers.
 * Only applied when the mod is installed on the client; a vanilla client simply
 * does not see the fog.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void nightfall$modifierFog(Camera camera, int renderDistance, DeltaTracker deltaTracker,
                                       float partialTick, ClientLevel level, boolean thickFog,
                                       CallbackInfoReturnable<FogData> cir) {
        FogData data = cir.getReturnValue();
        if (data == null) {
            return;
        }
        if (ClientModifierState.isFog()) {
            data.environmentalStart = Math.min(data.environmentalStart, 2.0f);
            data.environmentalEnd = Math.min(data.environmentalEnd, 20.0f);
        } else if (ClientModifierState.isDarkness()) {
            data.environmentalEnd = Math.min(data.environmentalEnd, 48.0f);
        }
    }
}
