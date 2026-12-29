package dev.fall1ar.nightfall;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Night modifiers: one random theme per night that changes how the night plays.
 *
 * <p>The modifier for a night is a pure function of the night number and the
 * configured {@code allowedModifiers} list, so a server restart or
 * {@code /nightreload} never rerolls it. Blood moon nights skip modifiers so
 * the two events never stack into an unwinnable night.</p>
 */
public enum NightModifier {
    /** Thick fog closes in. */
    FOG("fog"),
    /** Natural sky light no longer counts: only torches and other block light keep mobs away. */
    DARKNESS("darkness"),
    /** Hostile mobs get an extra speed boost on top of the curve. */
    SWIFT("swift"),
    /** Extra hostile spawn attempts around every player. */
    SWARM("swarm"),
    /** More elites than usual. */
    ARMORED("armored");

    private final String id;

    NightModifier(String id) {
        this.id = id;
    }

    /** Config id of this modifier, for example {@code "fog"}. */
    public String id() {
        return id;
    }

    /** Translation key suffix for this modifier, for example {@code nightfall.modifier.fog}. */
    public String translationKey() {
        return "nightfall.modifier." + id;
    }

    /** Looks up a modifier by its config id, ignoring case and surrounding spaces. */
    public static Optional<NightModifier> byId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (NightModifier modifier : values()) {
            if (modifier.id.equals(normalized)) {
                return Optional.of(modifier);
            }
        }
        return Optional.empty();
    }

    /**
     * Modifiers the config allows, in declaration order. An empty
     * {@code allowedModifiers} list means every modifier is allowed.
     */
    public static List<NightModifier> allowed(NightfallConfig cfg) {
        List<NightModifier> result = new ArrayList<>();
        if (cfg.allowedModifiers == null || cfg.allowedModifiers.isEmpty()) {
            for (NightModifier modifier : values()) {
                result.add(modifier);
            }
            return result;
        }
        for (String id : cfg.allowedModifiers) {
            byId(id).ifPresent(result::add);
        }
        return result;
    }

    /**
     * Modifier for the given night, or empty when modifiers are disabled, the
     * night is a blood moon night, or no allowed modifier is configured.
     */
    public static Optional<NightModifier> forNight(int night, NightfallConfig cfg) {
        if (!cfg.modifiersEnabled || night <= 0) {
            return Optional.empty();
        }
        if (DifficultyCurve.isBloodMoonNight(night, cfg)) {
            return Optional.empty();
        }
        List<NightModifier> options = allowed(cfg);
        if (options.isEmpty()) {
            return Optional.empty();
        }
        int index = (int) Math.floorMod(splitmix(night), options.size());
        return Optional.of(options.get(index));
    }

    /** Convenience overload for callers that only have the night number and config. */
    public static NightModifier forNightOrNull(int night, NightfallConfig cfg) {
        return forNight(night, cfg).orElse(null);
    }

    /** SplitMix64 finalizer: a small, well-distributed, stable hash of the night number. */
    static long splitmix(long value) {
        long z = value + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
