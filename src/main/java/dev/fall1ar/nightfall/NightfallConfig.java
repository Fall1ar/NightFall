package dev.fall1ar.nightfall;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mod settings stored in {@code config/nightfall.json}.
 * Defaults match the configuration section of README.md.
 */
public final class NightfallConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "nightfall.json";
    private static Path configDirectory = Path.of("config");

    /** Sets the directory that holds {@code nightfall.json}; called by the loader entry point. */
    public static void setConfigDirectory(Path directory) {
        configDirectory = directory;
    }

    private static Path configPath() {
        return configDirectory.resolve(FILE_NAME);
    }

    /** Master switch. When false, no bonuses, events, announcements or boss bar are applied. */
    public boolean enabled = true;
    /** When true, a night only counts if at least one player slept through it. */
    public boolean countOnlyWhenSleeping = false;
    /** When true, players cannot sleep during a blood moon or boss night. */
    public boolean preventSleepOnEventNights = true;

    /** Bonus max health per night and its cap. */
    public double hpPerNight = 0.5;
    public double hpCap = 20.0;
    /** Bonus attack damage per night and its cap. */
    public double damagePerNight = 0.25;
    public double damageCap = 4.0;
    /** Bonus movement speed per night (0.005 = +0.5%) and its cap. */
    public double speedPerNight = 0.005;
    public double speedCap = 0.15;

    /** Chat announcements on sunset. */
    public boolean announceInChat = true;

    /** Elite mobs: one may spawn every {@code eliteEveryNights} nights with {@code eliteChance} probability. */
    public boolean eliteMobsEnabled = true;
    public int eliteEveryNights = 5;
    public double eliteChance = 0.15;

    /** Blood moons: every {@code bloodMoonEveryNights} nights spawns are denser and mobs do not burn in sunlight. */
    public boolean bloodMoonEnabled = true;
    public int bloodMoonEveryNights = 10;
    /** Extra spawn attempts per player every 5 seconds during a blood moon (2.0 = two attempts). */
    public double bloodMoonSpawnMultiplier = 2.0;
    /** Upper bound of nearby monsters around a player during a blood moon (lag protection). */
    public int bloodMoonMobCap = 40;
    /** Mobs spawned during a blood moon are shielded from sunlight. */
    public boolean bloodMoonMobsDontBurn = true;

    /**
     * Entity ids that blood moons may spawn around players (default zombie,
     * skeleton, spider, creeper). Ids in {@code excludedEntities} are skipped.
     */
    public List<String> bloodMoonMobs = new ArrayList<>(BloodMoonHandler.DEFAULT_SPAWN_IDS);

    /**
     * Boss night: every {@code bossNightEveryNights} nights a named mini-boss
     * rises near each overworld player.
     */
    public boolean bossNightEnabled = true;
    public int bossNightEveryNights = 25;
    /** Boss health is {@code (20 + curve bonus) * bossHealthMultiplier}. */
    public double bossHealthMultiplier = 4.0;
    /** Boss mob: {@code minecraft:zombie} or {@code minecraft:skeleton}. */
    public String bossMob = "minecraft:zombie";
    /** Permanent max health the killer gains per boss kill, and the total cap. */
    public double bossKillBonusHealth = 1.0;
    public double bossKillBonusHealthCap = 5.0;

    /** Reward scaling: extra XP from hostile kills, bonus loot from elites, survivor buff. */
    public boolean xpBonusEnabled = true;
    /** Extra XP fraction per night (0.05 = +5%) and its cap. */
    public double xpBonusPerNight = 0.05;
    public double xpBonusCap = 1.0;
    public boolean eliteLootEnabled = true;
    public double eliteLootChance = 0.35;
    public boolean bloodMoonSurvivorBuffEnabled = true;
    public int bloodMoonSurvivorBuffSeconds = 300;

    /**
     * Night modifiers: one random theme per night, chosen deterministically from
     * the night number. Blood moon nights skip modifiers.
     */
    public boolean modifiersEnabled = true;
    /** Modifier ids that may be picked; an empty list allows every modifier. */
    public List<String> allowedModifiers = new ArrayList<>();
    /** Extra movement speed for the {@code swift} modifier (0.25 = +25%). */
    public double swiftSpeedBonus = 0.25;
    /** Elite chance multiplier for the {@code armored} modifier. */
    public double armoredEliteMultiplier = 3.0;
    /** Extra hostile spawn attempts per player every 5 seconds during a {@code swarm} night. */
    public double swarmSpawnMultiplier = 2.0;

    /** Boss bar with the current night. */
    public boolean bossBarEnabled = true;
    public boolean bossBarOnlyAtNight = true;

    /** Sounds and particles for elite mobs and blood moons. */
    public boolean soundsEnabled = true;
    public boolean particlesEnabled = true;

    /**
     * Message language: {@code "auto"} follows each player's Minecraft language,
     * any other value forces that language code (for example {@code "en_us"}).
     */
    public String language = "auto";

    /**
     * Entity ids that never receive Nightfall bonuses or elite status.
     * Bosses (Ender Dragon, Wither) are always excluded in code as well.
     */
    public List<String> excludedEntities = new ArrayList<>(List.of(
            "minecraft:ender_dragon",
            "minecraft:wither"
    ));

    /**
     * Difficulty profiles: presets of the curve, caps, elite chance and blood
     * moon spawn multiplier, applied with {@code /nightprofile <name>}.
     */
    public String defaultProfile = Profiles.NORMAL;
    public Map<String, Profiles.Profile> profiles = Profiles.defaults();

    /** Vanilla permission level required for administrative commands (0-4, 2 = gamemasters/ops). */
    public int commandPermissionLevel = 2;

    public static NightfallConfig load() {
        Path path = configPath();
        if (!Files.exists(path)) {
            NightfallConfig config = new NightfallConfig();
            config.validate();
            config.applyDefaultProfile();
            config.save(path);
            return config;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            NightfallConfig config = GSON.fromJson(reader, NightfallConfig.class);
            if (config == null) {
                throw new JsonParseException("empty config file");
            }
            config.validate();
            // Rewrite the file so newly added fields appear in the player's config.
            config.save(path);
            return config;
        } catch (IOException | JsonParseException e) {
            NightfallMod.LOGGER.error("Could not read {}, using defaults", path, e);
            NightfallConfig config = new NightfallConfig();
            config.validate();
            return config;
        }
    }

    /**
     * Clamps coefficients to safe values: negative bonuses are forbidden so the mod
     * never weakens mobs, probabilities stay within 0..1 and lists are normalized.
     */
    public void validate() {
        hpPerNight = Math.max(0.0, hpPerNight);
        hpCap = Math.max(0.0, hpCap);
        damagePerNight = Math.max(0.0, damagePerNight);
        damageCap = Math.max(0.0, damageCap);
        speedPerNight = Math.max(0.0, speedPerNight);
        speedCap = Math.max(0.0, speedCap);

        eliteEveryNights = Math.max(0, eliteEveryNights);
        eliteChance = clamp(eliteChance, 0.0, 1.0);

        bloodMoonEveryNights = Math.max(0, bloodMoonEveryNights);
        bloodMoonSpawnMultiplier = clamp(bloodMoonSpawnMultiplier, 0.0, 10.0);
        bloodMoonMobCap = Math.max(0, bloodMoonMobCap);
        bloodMoonMobs = BloodMoonHandler.normalizeSpawnList(bloodMoonMobs);
        bossNightEveryNights = Math.max(0, bossNightEveryNights);
        bossHealthMultiplier = clamp(bossHealthMultiplier, 1.0, 50.0);
        bossMob = normalizeBossMob(bossMob);
        bossKillBonusHealth = clamp(bossKillBonusHealth, 0.0, 20.0);
        bossKillBonusHealthCap = clamp(bossKillBonusHealthCap, 0.0, 100.0);
        xpBonusPerNight = clamp(xpBonusPerNight, 0.0, 10.0);
        xpBonusCap = clamp(xpBonusCap, 0.0, 100.0);
        eliteLootChance = clamp(eliteLootChance, 0.0, 1.0);
        bloodMoonSurvivorBuffSeconds = (int) clamp(bloodMoonSurvivorBuffSeconds, 0, 3600);
        swiftSpeedBonus = clamp(swiftSpeedBonus, 0.0, 2.0);
        armoredEliteMultiplier = clamp(armoredEliteMultiplier, 1.0, 10.0);
        swarmSpawnMultiplier = clamp(swarmSpawnMultiplier, 0.0, 10.0);

        commandPermissionLevel = (int) clamp(commandPermissionLevel, 0, 4);

        if (language == null || language.isBlank()) {
            language = "auto";
        } else {
            language = language.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        }

        if (excludedEntities == null) {
            excludedEntities = new ArrayList<>();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String id : excludedEntities) {
            if (id == null) {
                continue;
            }
            String value = id.trim().toLowerCase(Locale.ROOT);
            if (!value.isEmpty()) {
                normalized.add(value);
            }
        }
        excludedEntities = new ArrayList<>(normalized);

        if (allowedModifiers == null) {
            allowedModifiers = new ArrayList<>();
        }
        LinkedHashSet<String> allowed = new LinkedHashSet<>();
        for (String id : allowedModifiers) {
            if (id == null) {
                continue;
            }
            String value = id.trim().toLowerCase(Locale.ROOT);
            if (NightModifier.byId(value).isPresent()) {
                allowed.add(value);
            }
        }
        allowedModifiers = new ArrayList<>(allowed);

        LinkedHashMap<String, Profiles.Profile> normalizedProfiles = new LinkedHashMap<>();
        if (profiles != null) {
            for (Map.Entry<String, Profiles.Profile> entry : profiles.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null) {
                    continue;
                }
                String key = Profiles.normalizeName(entry.getKey());
                if (key.isEmpty()) {
                    continue;
                }
                Profiles.Profile profile = entry.getValue();
                profile.hpPerNight = Math.max(0.0, profile.hpPerNight);
                profile.hpCap = Math.max(0.0, profile.hpCap);
                profile.damagePerNight = Math.max(0.0, profile.damagePerNight);
                profile.damageCap = Math.max(0.0, profile.damageCap);
                profile.speedPerNight = Math.max(0.0, profile.speedPerNight);
                profile.speedCap = Math.max(0.0, profile.speedCap);
                profile.eliteChance = clamp(profile.eliteChance, 0.0, 1.0);
                profile.bloodMoonSpawnMultiplier = clamp(profile.bloodMoonSpawnMultiplier, 0.0, 10.0);
                normalizedProfiles.put(key, profile);
            }
        }
        for (Map.Entry<String, Profiles.Profile> entry : Profiles.defaults().entrySet()) {
            normalizedProfiles.putIfAbsent(entry.getKey(), entry.getValue());
        }
        profiles = normalizedProfiles;
        defaultProfile = Profiles.normalizeName(defaultProfile);
        if (!profiles.containsKey(defaultProfile)) {
            defaultProfile = profiles.containsKey(Profiles.NORMAL)
                    ? Profiles.NORMAL
                    : profiles.keySet().iterator().next();
        }
    }

    /** Applies the configured default profile to the main values (used for a new config). */
    public void applyDefaultProfile() {
        Profiles.Profile profile = profiles == null ? null : profiles.get(defaultProfile);
        if (profile != null) {
            Profiles.apply(this, profile);
        }
    }

    /** Writes the current values back to {@code config/nightfall.json}. */
    public void save() {
        save(configPath());
    }

    /** Copies all values from {@code other} into this instance (used by /nightreload). */
    public void copyFrom(NightfallConfig other) {
        this.enabled = other.enabled;
        this.countOnlyWhenSleeping = other.countOnlyWhenSleeping;
        this.preventSleepOnEventNights = other.preventSleepOnEventNights;
        this.hpPerNight = other.hpPerNight;
        this.hpCap = other.hpCap;
        this.damagePerNight = other.damagePerNight;
        this.damageCap = other.damageCap;
        this.speedPerNight = other.speedPerNight;
        this.speedCap = other.speedCap;
        this.announceInChat = other.announceInChat;
        this.eliteMobsEnabled = other.eliteMobsEnabled;
        this.eliteEveryNights = other.eliteEveryNights;
        this.eliteChance = other.eliteChance;
        this.bloodMoonEnabled = other.bloodMoonEnabled;
        this.bloodMoonEveryNights = other.bloodMoonEveryNights;
        this.bloodMoonSpawnMultiplier = other.bloodMoonSpawnMultiplier;
        this.bloodMoonMobCap = other.bloodMoonMobCap;
        this.bloodMoonMobsDontBurn = other.bloodMoonMobsDontBurn;
        this.bloodMoonMobs = new ArrayList<>(other.bloodMoonMobs);
        this.bossNightEnabled = other.bossNightEnabled;
        this.bossNightEveryNights = other.bossNightEveryNights;
        this.bossHealthMultiplier = other.bossHealthMultiplier;
        this.bossMob = other.bossMob;
        this.bossKillBonusHealth = other.bossKillBonusHealth;
        this.bossKillBonusHealthCap = other.bossKillBonusHealthCap;
        this.xpBonusEnabled = other.xpBonusEnabled;
        this.xpBonusPerNight = other.xpBonusPerNight;
        this.xpBonusCap = other.xpBonusCap;
        this.eliteLootEnabled = other.eliteLootEnabled;
        this.eliteLootChance = other.eliteLootChance;
        this.bloodMoonSurvivorBuffEnabled = other.bloodMoonSurvivorBuffEnabled;
        this.bloodMoonSurvivorBuffSeconds = other.bloodMoonSurvivorBuffSeconds;
        this.modifiersEnabled = other.modifiersEnabled;
        this.allowedModifiers = new ArrayList<>(other.allowedModifiers);
        this.swiftSpeedBonus = other.swiftSpeedBonus;
        this.armoredEliteMultiplier = other.armoredEliteMultiplier;
        this.swarmSpawnMultiplier = other.swarmSpawnMultiplier;
        this.bossBarEnabled = other.bossBarEnabled;
        this.bossBarOnlyAtNight = other.bossBarOnlyAtNight;
        this.soundsEnabled = other.soundsEnabled;
        this.particlesEnabled = other.particlesEnabled;
        this.language = other.language;
        this.excludedEntities = new ArrayList<>(other.excludedEntities);
        this.defaultProfile = other.defaultProfile;
        this.profiles = new LinkedHashMap<>();
        if (other.profiles != null) {
            for (Map.Entry<String, Profiles.Profile> entry : other.profiles.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    this.profiles.put(entry.getKey(), entry.getValue().copy());
                }
            }
        }
        this.commandPermissionLevel = other.commandPermissionLevel;
    }

    /** Accepts only the two supported boss mobs; anything else becomes a zombie. */
    public static String normalizeBossMob(String id) {
        if (id == null) {
            return "minecraft:zombie";
        }
        String value = id.trim().toLowerCase(Locale.ROOT);
        if (value.equals("skeleton") || value.equals("minecraft:skeleton")) {
            return "minecraft:skeleton";
        }
        return "minecraft:zombie";
    }

    private static double clamp(double value, double min, double max) {
        if (Double.isNaN(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    private void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            NightfallMod.LOGGER.error("Could not save {}", path, e);
        }
    }
}
