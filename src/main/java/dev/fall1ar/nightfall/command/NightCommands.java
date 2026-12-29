package dev.fall1ar.nightfall.command;

import dev.fall1ar.nightfall.DifficultyCurve;
import dev.fall1ar.nightfall.NightfallConfig;
import dev.fall1ar.nightfall.NightfallState;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.Locale;

/**
 * Команды мода:
 * <ul>
 *     <li>{@code /nightinfo} — всем;</li>
 *     <li>{@code /nightreset} — операторам (уровень 2);</li>
 *     <li>{@code /nightset <n>} — операторам (уровень 2).</li>
 * </ul>
 */
public final class NightCommands {
    private NightCommands() {
    }

    public static void register(NightfallConfig config) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("nightinfo")
                    .executes(context -> info(context.getSource(), config)));

            dispatcher.register(Commands.literal("nightreset")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                    .executes(context -> reset(context.getSource())));

            dispatcher.register(Commands.literal("nightset")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                    .then(Commands.argument("n", IntegerArgument.integer(1, 1_000_000))
                            .executes(context -> set(context.getSource(),
                                    IntegerArgument.getInteger(context, "n")))));
        });
    }

    private static int info(CommandSourceStack source, NightfallConfig config) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = server.overworld().getOverworldClockTime();
        boolean isNight = NightfallState.isNightTime(clockTime);
        int nightNumber = state.getNight() + 1;

        Component message;
        if (isNight) {
            message = Component.literal(String.format(Locale.ROOT,
                    "Ночь %d (идёт). Бонусы мобов: +%.1f HP, +%.2f урона, +%.1f%% скорости.",
                    nightNumber,
                    DifficultyCurve.hpBonus(nightNumber, config),
                    DifficultyCurve.damageBonus(nightNumber, config),
                    DifficultyCurve.speedBonus(nightNumber, config) * 100.0));
        } else {
            message = Component.literal(String.format(Locale.ROOT,
                    "Пройдено ночей: %d. Следующая ночь — %d: +%.1f HP, +%.2f урона, +%.1f%% скорости.",
                    state.getNight(),
                    nightNumber,
                    DifficultyCurve.hpBonus(nightNumber, config),
                    DifficultyCurve.damageBonus(nightNumber, config),
                    DifficultyCurve.speedBonus(nightNumber, config) * 100.0));
        }
        if (!config.enabled) {
            message = message.copy().append(Component.literal(" (мод выключен в конфиге)"));
        }
        Component result = message;
        source.sendSuccess(() -> result, false);
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        state.reset(server.overworld().getOverworldClockTime());
        source.sendSuccess(() -> Component.literal("Счётчик ночей сброшен: пройдено ночей — 0."), true);
        return 1;
    }

    private static int set(CommandSourceStack source, int nightNumber) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = server.overworld().getOverworldClockTime();
        state.setNightForCommand(nightNumber, clockTime);
        if (NightfallState.isNightTime(clockTime)) {
            source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                    "Текущая ночь установлена: %d.", nightNumber)), true);
        } else {
            source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                    "Следующая ночь установлена: %d.", nightNumber)), true);
        }
        return 1;
    }
}
