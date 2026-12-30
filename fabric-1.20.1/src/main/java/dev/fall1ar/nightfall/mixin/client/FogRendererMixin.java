package dev.fall1ar.nightfall.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.fall1ar.nightfall.client.ClientModifierState;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client-only visual for the {@code fog} and {@code darkness} night modifiers.
 * Only applied when the mod is installed on the client; a vanilla client simply
 * does not see the fog.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void nightfall$modifierFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                       boolean thickFog, float partialTick, CallbackInfo ci) {
        if (ClientModifierState.isFog()) {
            RenderSystem.setShaderFogStart(Math.min(RenderSystem.getShaderFogStart(), 2.0f));
            RenderSystem.setShaderFogEnd(Math.min(RenderSystem.getShaderFogEnd(), 20.0f));
        } else if (ClientModifierState.isDarkness()) {
            RenderSystem.setShaderFogEnd(Math.min(RenderSystem.getShaderFogEnd(), 48.0f));
        }
    }
}
