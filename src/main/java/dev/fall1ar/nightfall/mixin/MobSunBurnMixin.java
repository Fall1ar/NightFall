package dev.fall1ar.nightfall.mixin;

import dev.fall1ar.nightfall.BloodMoonHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mobs spawned during a blood moon carry the {@code nightfall_blood_moon} tag
 * and are shielded from sunlight until they die.
 */
@Mixin(Mob.class)
public abstract class MobSunBurnMixin {
    @Inject(method = "isSunBurnTick()Z", at = @At("HEAD"), cancellable = true)
    private void nightfall$preventBloodMoonSunBurn(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self.entityTags().contains(BloodMoonHandler.BLOOD_MOON_TAG)) {
            cir.setReturnValue(false);
        }
    }
}
