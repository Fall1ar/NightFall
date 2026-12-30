package dev.fall1ar.nightfall.mixin;

import com.mojang.datafixers.util.Either;
import dev.fall1ar.nightfall.NightEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blocks sleeping during event nights (blood moons and boss nights) when
 * {@code preventSleepOnEventNights} is on, so players cannot skip them.
 * In 1.20.1 the sleeping problem has no custom message, so the localized
 * reason is sent to the player directly before refusing the bed.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerSleepMixin {
    @Inject(
            method = "startSleepInBed(Lnet/minecraft/core/BlockPos;)Lcom/mojang/datafixers/util/Either;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void nightfall$blockSleepOnEventNight(BlockPos pos,
                                                  CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (NightEventHandler.blockSleepOnEventNight(self)) {
            cir.setReturnValue(Either.left(Player.BedSleepingProblem.OTHER_PROBLEM));
        }
    }
}
