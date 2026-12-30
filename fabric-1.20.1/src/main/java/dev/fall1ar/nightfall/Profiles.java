package dev.fall1ar.nightfall;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Difficulty profiles: named presets of the curve, caps, elite chance and blood
 * moon spawn multiplier. {@code /nightprofile <name>} writes a preset into the
 * config, and the active profile is detected by comparing the current values
 * with the presets, so hand-edited configs are reported as {@code custom}.
 */
public final class Profiles {
    public static final String CHILL = "chill";
    public static final String NORMAL = "normal";
    public static final String HARDCORE = "hardcore";
    public static final String CUSTOM = "custom";

    private static final double EPSILON = 1e-9;

    /** One difficulty preset. Fields mirror the matching config options. */
    public static final class Profile {
        public double hpPerNight;
        public double hpCap;
        public double damagePerNight;
        public double damageCap;
        public double speedPerNight;
        public double speedCap;
        public double eliteChance;
        public double bloodMoonSpawnMultiplier;

        public Profile() {
        }

        public Profile(double hpPerNight, double hpCap, double damagePerNight, double damageCap,
                       double speedPerNight, double speedCap, double eliteChance, double bloodMoonSpawnMultiplier) {
            this.hpPerNight = hpPerNight;
            this.hpCap = hpCap;
            this.damagePerNight = damagePerNight;
            this.damageCap = damageCap;
            this.speedPerNight = speedPerNight;
            this.speedCap = speedCap;
            this.eliteChance = eliteChance;
            this.bloodMoonSpawnMultiplier = bloodMoonSpawnMultiplier;
        }

        public Profile copy() {
            return new Profile(hpPerNight, hpCap, damagePerNight, damageCap, speedPerNight, speedCap,
                    eliteChance, bloodMoonSpawnMultiplier);
        }
    }

    private Profiles() {
    }

    /** Built-in presets: chill, normal (the default curve) and hardcore. */
    public static LinkedHashMap<String, Profile> defaults() {
        LinkedHashMap<String, Profile> profiles = new LinkedHashMap<>();
        profiles.put(CHILL, new Profile(0.25, 10.0, 0.1, 2.0, 0.0025, 0.08, 0.08, 1.0));
        profiles.put(NORMAL, new Profile(0.5, 20.0, 0.25, 4.0, 0.005, 0.15, 0.15, 2.0));
        profiles.put(HARDCORE, new Profile(0.75, 40.0, 0.4, 8.0, 0.0075, 0.25, 0.25, 3.0));
        return profiles;
    }

    /** Normalizes a profile name (trimmed, lower case). */
    public static String normalizeName(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    /** Looks up a profile by name, ignoring case and spaces; {@code null} when unknown. */
    public static Profile byName(NightfallConfig cfg, String name) {
        if (cfg.profiles == null) {
            return null;
        }
        return cfg.profiles.get(normalizeName(name));
    }

    /** Writes the preset's values into the live config. */
    public static void apply(NightfallConfig cfg, Profile profile) {
        cfg.hpPerNight = profile.hpPerNight;
        cfg.hpCap = profile.hpCap;
        cfg.damagePerNight = profile.damagePerNight;
        cfg.damageCap = profile.damageCap;
        cfg.speedPerNight = profile.speedPerNight;
        cfg.speedCap = profile.speedCap;
        cfg.eliteChance = profile.eliteChance;
        cfg.bloodMoonSpawnMultiplier = profile.bloodMoonSpawnMultiplier;
    }

    /** Whether the config's curve values equal the preset. */
    public static boolean matches(NightfallConfig cfg, Profile profile) {
        return close(cfg.hpPerNight, profile.hpPerNight)
                && close(cfg.hpCap, profile.hpCap)
                && close(cfg.damagePerNight, profile.damagePerNight)
                && close(cfg.damageCap, profile.damageCap)
                && close(cfg.speedPerNight, profile.speedPerNight)
                && close(cfg.speedCap, profile.speedCap)
                && close(cfg.eliteChance, profile.eliteChance)
                && close(cfg.bloodMoonSpawnMultiplier, profile.bloodMoonSpawnMultiplier);
    }

    /** Name of the profile matching the current config, or {@code "custom"}. */
    public static String activeProfile(NightfallConfig cfg) {
        if (cfg.profiles != null) {
            for (Map.Entry<String, Profile> entry : cfg.profiles.entrySet()) {
                if (entry.getValue() != null && matches(cfg, entry.getValue())) {
                    return entry.getKey();
                }
            }
        }
        return CUSTOM;
    }

    /** Translation key for a profile display name. */
    public static String translationKey(String profileName) {
        return "nightfall.profile." + profileName;
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) <= EPSILON;
    }
}
