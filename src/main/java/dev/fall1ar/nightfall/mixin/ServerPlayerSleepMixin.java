package dev.fall1ar.nightfall.mixin;

import com.mojang.datafixers.util.Either;
import dev.fall1ar.nightfall.DifficultyCurve;
import dev.fall1ar.nightfall.NightfallConfig;
import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.NightfallState;
import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blocks sleeping during event nights (blood moons and boss nights) when
 * {@code preventSleepOnEventNights} is on, so players cannot skip them.
 * The vanilla bed logic displays the returned problem message to the player.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerSleepMixin {
    @Inject(
            method = "startSleepInBed(Lnet/minecraft/world/level/block/AbstractBedBlock;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/attribute/BedRule;Lnet/minecraft/core/BlockPos;)Lcom/mojang/datafixers/util/Either;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void nightfall$blockSleepOnEventNight(AbstractBedBlock bed, BlockState state, BedRule rule,
                                                  BlockPos pos, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        NightfallConfig cfg = NightfallMod.config();
        if (!cfg.enabled || !cfg.preventSleepOnEventNights) {
            return;
        }
        if (!(self.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        long clockTime = level.getOverworldClockTime();
        if (!NightfallState.isNightTime(clockTime)) {
            return;
        }
        NightfallState worldState = NightfallState.get(level.getServer());
        int nightNumber = worldState.getNight() + 1;
        boolean bloodMoon = DifficultyCurve.isBloodMoonNight(nightNumber, cfg);
        boolean bossNight = DifficultyCurve.isBossNight(nightNumber, cfg);
        if (!bloodMoon && !bossNight) {
            return;
        }
        String key = bloodMoon ? "nightfall.sleep.blocked.blood_moon" : "nightfall.sleep.blocked.boss";
        String language = PlayerLanguage.of(self, cfg);
        Component message = Component.literal(Messages.format(language, key));
        cir.setReturnValue(Either.left(new Player.BedSleepingProblem(message)));
    }
}
