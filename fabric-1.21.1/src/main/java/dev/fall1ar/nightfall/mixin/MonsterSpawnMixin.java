package dev.fall1ar.nightfall.mixin;

import dev.fall1ar.nightfall.ModifierEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * During a {@code darkness} night natural sky light no longer counts for
 * monster spawning: only block light (torches, lava, glowstone) keeps mobs out.
 */
@Mixin(Monster.class)
public abstract class MonsterSpawnMixin {
    @Inject(method = "isDarkEnoughToSpawn", at = @At("HEAD"), cancellable = true)
    private static void nightfall$darknessModifier(ServerLevelAccessor level, BlockPos pos, RandomSource random,
                                                  CallbackInfoReturnable<Boolean> cir) {
        if (ModifierEffects.isDarknessNight(level)) {
            cir.setReturnValue(level.getBrightness(LightLayer.BLOCK, pos) <= 0);
        }
    }
}
