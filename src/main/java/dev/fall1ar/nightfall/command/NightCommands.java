package dev.fall1ar.nightfall.command;

import dev.fall1ar.nightfall.DifficultyCurve;
import dev.fall1ar.nightfall.LootHandler;
import dev.fall1ar.nightfall.NightfallConfig;
import dev.fall1ar.nightfall.NightfallMod;
import dev.fall1ar.nightfall.NightfallState;
import dev.fall1ar.nightfall.NightModifier;
import dev.fall1ar.nightfall.Profiles;
import dev.fall1ar.nightfall.i18n.Messages;
import dev.fall1ar.nightfall.i18n.PlayerLanguage;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mod commands:
 * <ul>
 *     <li>{@code /nightinfo [details]} — everyone;</li>
 *     <li>{@code /nightreset [record]} — operators (configurable permission level);</li>
 *     <li>{@code /nightset <n>} — operators;</li>
 *     <li>{@code /nightadd <n>} — operators;</li>
 *     <li>{@code /nightreload} — operators;</li>
 *     <li>{@code /nightprofile [name]} — operators.</li>
 * </ul>
 */
public final class NightCommands {
    private NightCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("nightinfo")
                    .executes(context -> info(context.getSource(), false))
                    .then(Commands.literal("details")
                            .executes(context -> info(context.getSource(), true))));
            PermissionProviderCheck<CommandSourceStack> admin = adminRequirement();
            dispatcher.register(Commands.literal("nightreset")
                    .requires(admin)
                    .executes(context -> reset(context.getSource()))
                    .then(Commands.literal("record")
                            .executes(context -> resetRecord(context.getSource()))));
            dispatcher.register(Commands.literal("nightset")
                    .requires(admin)
                    .then(Commands.argument("n", IntegerArgument.integer(1, 1_000_000))
                            .executes(context -> set(context.getSource(),
                                    IntegerArgument.getInteger(context, "n")))));
            dispatcher.register(Commands.literal("nightadd")
                    .requires(admin)
                    .then(Commands.argument("n", IntegerArgument.integer(1, 1_000_000))
                            .executes(context -> add(context.getSource(),
                                    IntegerArgument.getInteger(context, "n")))));
            dispatcher.register(Commands.literal("nightreload")
                    .requires(admin)
                    .executes(context -> reload(context.getSource())));
            dispatcher.register(Commands.literal("nightprofile")
                    .requires(admin)
                    .executes(context -> profileList(context.getSource()))
                    .then(Commands.argument("profile", StringArgument.word())
                            .suggests((context, builder) -> {
                                String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
                                for (String name : NightfallMod.config().profiles.keySet()) {
                                    if (name.startsWith(remaining)) {
                                        builder.suggest(name);
                                    }
                                }
                                return builder.buildFuture();
                            })
                            .executes(context -> profileApply(context.getSource(),
                                    StringArgument.getString(context, "profile")))));
        });
    }

    /**
     * Permission predicate for administrative commands. It reads the configured
     * level on every check, so changing {@code commandPermissionLevel} and running
     * {@code /nightreload} takes effect without a restart.
     */
    private static PermissionProviderCheck<CommandSourceStack> adminRequirement() {
        PermissionCheck dynamic = new PermissionCheck() {
            @Override
            public boolean check(PermissionSet permissions) {
                return permissionCheck(NightfallMod.config().commandPermissionLevel).check(permissions);
            }

            @Override
            public MapCodec<? extends PermissionCheck> codec() {
                return CommandPermissionLevels.LEVEL_GAMEMASTERS.codec();
            }
        };
        return new PermissionProviderCheck<CommandSourceStack>(dynamic).cast();
    }

    private static PermissionCheck permissionCheck(int level) {
        return switch (level) {
            case 0 -> CommandPermissionLevels.LEVEL_ALL;
            case 1 -> CommandPermissionLevels.LEVEL_MODERATORS;
            case 2 -> CommandPermissionLevels.LEVEL_GAMEMASTERS;
            case 3 -> CommandPermissionLevels.LEVEL_ADMINS;
            default -> CommandPermissionLevels.LEVEL_OWNERS;
        };
    }

    private static int info(CommandSourceStack source, boolean details) {
        NightfallConfig cfg = NightfallMod.config();
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = server.overworld().getOverworldClockTime();
        boolean isNight = NightfallState.isNightTime(clockTime);
        int nightNumber = state.currentNightNumber(clockTime);
        double hp = DifficultyCurve.hpBonus(nightNumber, cfg);
        double damage = DifficultyCurve.damageBonus(nightNumber, cfg);
        double speed = DifficultyCurve.speedBonus(nightNumber, cfg) * 100.0;
        String language = PlayerLanguage.forSource(source, cfg);

        if (!details) {
            String text;
            if (isNight) {
                text = Messages.format(language, "nightfall.command.info.night",
                        nightNumber, hp, damage, speed);
                NightModifier modifier = NightModifier.forNightOrNull(nightNumber, cfg);
                if (modifier != null) {
                    text = text + " · " + Messages.format(language, "nightfall.command.info.modifier",
                            Messages.format(language, modifier.translationKey()));
                }
                if (cfg.bloodMoonEnabled && state.isBloodMoonActive()
                        && DifficultyCurve.isBloodMoonNight(nightNumber, cfg)) {
                    text = text + " · " + Messages.format(language, "nightfall.command.info.blood_moon");
                }
                if (DifficultyCurve.isBossNight(nightNumber, cfg)) {
                    text = text + " · " + Messages.format(language, "nightfall.command.info.boss");
                }
            } else {
                text = Messages.format(language, "nightfall.command.info.day",
                        state.getNight(), nightNumber, hp, damage, speed);
            }
            if (state.getBestNight() > 0) {
                text = text + " · " + Messages.format(language, "nightfall.command.info.record", state.getBestNight());
            }
            if (!cfg.enabled) {
                text = text + " · " + Messages.format(language, "nightfall.command.info.disabled");
            }
            final String line = text;
            source.sendSuccess(() -> Component.literal(line), false);
            return 1;
        }

        List<String> lines = new ArrayList<>();
        String header = Messages.format(language, "nightfall.command.details.header",
                nightNumber, state.getNight());
        if (!cfg.enabled) {
            header = header + " · " + Messages.format(language, "nightfall.command.info.disabled");
        }
        lines.add(header);
        lines.add(Messages.format(language, "nightfall.command.details.bonuses", hp, damage, speed));
        lines.add(Messages.format(language, "nightfall.command.details.record", state.getBestNight()));
        lines.add(Messages.format(language, "nightfall.command.details.profile",
                Messages.format(language, Profiles.translationKey(Profiles.activeProfile(cfg)))));
        NightModifier modifier = NightModifier.forNightOrNull(nightNumber, cfg);
        if (modifier != null) {
            lines.add(Messages.format(language, "nightfall.command.details.modifier",
                    Messages.format(language, modifier.translationKey())));
        } else {
            lines.add(Messages.format(language, "nightfall.command.details.modifier_none"));
        }
        boolean xpOn = cfg.xpBonusEnabled && cfg.xpBonusPerNight > 0.0;
        boolean lootOn = cfg.eliteLootEnabled && cfg.eliteLootChance > 0.0;
        if (xpOn || lootOn) {
            double xpPercent = LootHandler.xpBonusMultiplier(nightNumber, cfg) * 100.0;
            double lootPercent = lootOn ? cfg.eliteLootChance * 100.0 : 0.0;
            lines.add(Messages.format(language, "nightfall.command.details.rewards", xpPercent, lootPercent));
        }
        boolean eliteOn = cfg.eliteMobsEnabled && cfg.eliteEveryNights > 0;
        boolean bloodMoonOn = cfg.bloodMoonEnabled && cfg.bloodMoonEveryNights > 0;
        boolean bossOn = cfg.bossNightEnabled && cfg.bossNightEveryNights > 0;
        if (eliteOn) {
            lines.add(Messages.format(language, "nightfall.command.details.elite",
                    cfg.eliteEveryNights, DifficultyCurve.nextEliteNight(nightNumber, cfg)));
        }
        if (bloodMoonOn) {
            lines.add(Messages.format(language, "nightfall.command.details.blood_moon",
                    cfg.bloodMoonEveryNights, DifficultyCurve.nextBloodMoonNight(nightNumber, cfg)));
        }
        if (bossOn) {
            lines.add(Messages.format(language, "nightfall.command.details.boss",
                    cfg.bossNightEveryNights, DifficultyCurve.nextBossNight(nightNumber, cfg)));
            lines.add(Messages.format(language, "nightfall.command.details.boss_kills", state.getBossKills()));
        }
        if (!eliteOn && !bloodMoonOn && !bossOn) {
            lines.add(Messages.format(language, "nightfall.command.details.events_off"));
        }
        lines.add(Messages.format(language, "nightfall.command.details.excluded",
                cfg.excludedEntities.size()));
        lines.add(Messages.format(language, "nightfall.command.details.language", language));
        for (String text : lines) {
            final String line = text;
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        state.reset(server.overworld().getOverworldClockTime());
        NightfallConfig cfg = NightfallMod.config();
        String language = PlayerLanguage.forSource(source, cfg);
        String text = Messages.format(language, "nightfall.command.reset");
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int resetRecord(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        state.resetRecord();
        NightfallConfig cfg = NightfallMod.config();
        String language = PlayerLanguage.forSource(source, cfg);
        String text = Messages.format(language, "nightfall.command.reset_record");
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int set(CommandSourceStack source, int nightNumber) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = server.overworld().getOverworldClockTime();
        state.setNightForCommand(nightNumber, clockTime);
        NightfallConfig cfg = NightfallMod.config();
        String language = PlayerLanguage.forSource(source, cfg);
        String key = NightfallState.isNightTime(clockTime)
                ? "nightfall.command.set.current"
                : "nightfall.command.set.next";
        String text = Messages.format(language, key, nightNumber);
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int add(CommandSourceStack source, int amount) {
        MinecraftServer server = source.getServer();
        NightfallState state = NightfallState.get(server);
        long clockTime = server.overworld().getOverworldClockTime();
        int current = state.currentNightNumber(clockTime);
        int target = current + amount;
        state.setNightForCommand(target, clockTime);
        NightfallConfig cfg = NightfallMod.config();
        String language = PlayerLanguage.forSource(source, cfg);
        String text = Messages.format(language, "nightfall.command.add", amount, target);
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int profileList(CommandSourceStack source) {
        NightfallConfig cfg = NightfallMod.config();
        String language = PlayerLanguage.forSource(source, cfg);
        List<String> names = new ArrayList<>();
        for (String name : cfg.profiles.keySet()) {
            names.add(Messages.format(language, Profiles.translationKey(name)));
        }
        String active = Profiles.activeProfile(cfg);
        String text = Messages.format(language, "nightfall.command.profile.list",
                String.join(", ", names), Messages.format(language, Profiles.translationKey(active)));
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int profileApply(CommandSourceStack source, String name) {
        NightfallConfig cfg = NightfallMod.config();
        String language = PlayerLanguage.forSource(source, cfg);
        Profiles.Profile profile = Profiles.byName(cfg, name);
        if (profile == null) {
            String text = Messages.format(language, "nightfall.command.profile.unknown", name);
            source.sendFailure(Component.literal(text));
            return 0;
        }
        Profiles.apply(cfg, profile);
        cfg.validate();
        cfg.save();
        String display = Messages.format(language, Profiles.translationKey(Profiles.normalizeName(name)));
        String text = Messages.format(language, "nightfall.command.profile.applied", display);
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        NightfallConfig cfg = NightfallMod.reloadConfig();
        String language = PlayerLanguage.forSource(source, cfg);
        String text = Messages.format(language, "nightfall.command.reload");
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }
}
