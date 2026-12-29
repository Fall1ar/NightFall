# Nightfall — Technical Architecture

## 1. Stack

| Component | Version | Note |
|---|---|---|
| Minecraft Java | 26.4.1 | compatibility `~26.4.1` |
| Fabric Loader | 0.20.1 | |
| Fabric API | 0.170.1+26.4.1 | |
| Java | 25 | compiles the mod and runs Gradle |
| Gradle | 9.9.4 | wrapper included |
| Fabric Loom | 1.20-SNAPSHOT | `net.fabricmc.fabric-loom` |
| Mappings | none needed | jars are unobfuscated since 26.1, Mojang names |

`gradle.properties`:

```properties
minecraft_version=26.4.1
loader_version=0.20.1
loom_version=1.20-SNAPSHOT
fabric_api_version=0.170.1+26.4.1
```

`fabric.mod.json` dependencies:

```json
"depends": {
  "fabricloader": ">=0.20.1",
  "minecraft": "~26.4.1",
  "java": ">=25",
  "fabric-api": "*"
}
```

## 2. Project layout

```
nightfall/
├── build.gradle
├── gradle.properties
├── settings.gradle
├── gradlew
├── .github/workflows/          # CI build and release workflows
├── src/main/
│   ├── java/dev/fall1ar/nightfall/
│   │   ├── NightfallMod.java              // entry point (ModInitializer)
│   │   ├── NightfallState.java            // world SavedData
│   │   ├── NightfallConfig.java           // JSON config load/save/validate
│   │   ├── DifficultyCurve.java           // pure formulas and event schedule
│   │   ├── MobSpawnHandler.java           // attribute bonuses at spawn
│   │   ├── NightEventHandler.java         // sunset/dawn, chat announcements
│   │   ├── EliteMobHandler.java           // elite gear, effects, nameplate
│   │   ├── BloodMoonHandler.java          // blood moon spawns and cue
│   │   ├── NightBossBar.java              // per-player boss bar
│   │   ├── Exclusions.java                // boss and config exclusions
│   │   ├── i18n/
│   │   │   ├── Messages.java              // language loader and formatter
│   │   │   └── PlayerLanguage.java        // player/source language choice
│   │   ├── api/NightfallApi.java          // stable public state API
│   │   ├── command/NightCommands.java     // commands and permissions
│   │   └── mixin/MobSunBurnMixin.java     // blood-moon sunlight immunity
│   └── resources/
│       ├── fabric.mod.json
│       ├── nightfall.mixins.json
│       └── assets/nightfall/lang/*.json   // 43 language files
├── src/test/java/dev/fall1ar/nightfall/   // JUnit tests
└── docs/
```

## 3. Key classes

### NightfallState

Extends `SavedData`, stored in the overworld data storage. Uses a record codec with optional fields so old files load safely.

```java
public class NightfallState extends SavedData {
    public static final int FORMAT_VERSION = 1;
    public static final int DAY_TICKS = 24000;
    public static final int SUNSET_TICK = 12000;
    // night, bloodMoonActive, lastProcessedDay, lastAnnouncedDay,
    // sleptThisNight, configVersion
    public static NightfallState get(MinecraftServer server) { ... }
    public static boolean isNightTime(long clockTime) { ... }
    public int currentNightNumber(long clockTime) { ... }
}
```

`currentNightNumber` returns `night + 1` at night and `night` during the day, so bonuses always match the night in progress.

### DifficultyCurve

Pure functions with no Minecraft dependencies, covered by unit tests: `hpBonus`, `damageBonus`, `speedBonus`, `speedMultiplier`, `isEliteNight`, `isBloodMoonNight`, `nextEventNight`, `nextEliteNight`, `nextBloodMoonNight`, `bloodMoonSpawnAttempts`.

### NightEventHandler

Listens to `ServerTickEvents.END_LEVEL_TICK` for the overworld:
- At dawn (`dayIndex > lastProcessedDay`, day > 0): increments the night if survived, resets the blood moon flag and sleep flag, saves state.
- At sunset (first tick of a new night day): announces the night in each player's language, sets `bloodMoonActive`, starts the blood moon cue and warns about a blood moon tomorrow.
- `EntitySleepEvents.START_SLEEPING` records whether a player slept during the night.

### MobSpawnHandler

Listens to `ServerEntityEvents.ENTITY_LOAD`:
- ignores non-hostile entities, mobs loaded from disk, already processed mobs and excluded entities;
- adds `nightfall_processed` tag;
- applies permanent attribute modifiers `night_health` (+ value), `night_damage` (+ value) and `night_speed` (+ multiplier);
- tags blood-moon spawns with `nightfall_blood_moon`;
- rolls elite status via `EliteMobHandler`;
- fills health to the new maximum.

### EliteMobHandler

Tier is chosen by night: `<15` leather armor + stone sword, `15–29` iron, `>=30` diamond. Applies a random effect (Speed, Fire Resistance, Regeneration), a localized nameplate and optional particles/sound. Tag: `nightfall_elite`.

### BloodMoonHandler

At blood moon start plays `SoundEvents.RAID_HORN` and particles for each player. Every 100 ticks during an active blood moon it tries `bloodMoonSpawnMultiplier` spawns per player 12–28 blocks away in low light, respecting `bloodMoonMobCap` within 48 blocks. Spawns use `EntityType.spawn(..., EntitySpawnReason.EVENT)` and are limited to zombie, skeleton, spider and creeper. Tag: `nightfall_blood_moon`.

### NightBossBar

A `ServerBossEvent` per player (stable UUID derived from the player UUID), updated every 20 ticks. Shows `Night N`, `Night N · Elite` or `Blood Moon · Night N` in the player's language, with progress from 0 at sunset to 1 at dawn. Hidden during the day when `bossBarOnlyAtNight` is set, outside the overworld, or when disabled.

### Localization

`Messages` loads `/assets/nightfall/lang/<code>.json` from the classpath and caches it. `resolveLanguage` maps exact codes, aliases (`zh_hk`/`zh_mo` → `zh_tw`, `pt_pt` → `pt_br`), language prefixes (`en_gb` → `en_us`, `es_mx` → `es_es`) and falls back to `en_us`. `format` uses Java format strings and falls back to English on a missing key or bad pattern.

`PlayerLanguage.of(player, config)` returns `config.language` when forced, otherwise `player.clientInformation().language()` resolved through `Messages`. `forSource` handles command sources; `serverLanguage` is used for shared entity nameplates.

### NightCommands

Registered through `CommandRegistrationCallback`. Administrative commands use a `PermissionProviderCheck<CommandSourceStack>` wrapping a dynamic `PermissionCheck` that reads `config.commandPermissionLevel` on each check (0–4 mapped to `CommandPermissionLevels.LEVEL_*`), so `/nightreload` applies a changed level immediately. This is the predicate type Fabric's command API accepts.

### MobSunBurnMixin

`@Mixin(Mob.class)` injects at the head of `isSunBurnTick()Z` and returns `false` for entities tagged `nightfall_blood_moon`. Configured in `nightfall.mixins.json` (Java 25 compatibility).

### NightfallApi

Stable facade in `dev.fall1ar.nightfall.api`. Returns a `Snapshot` record and individual getters. See `docs/API.md`.

## 4. Data flow

```
Sunset (clock == 12000)
  └─ NightEventHandler: localized chat message, blood moon warning
       └─ BloodMoonHandler: if blood moon → flag + horn/particles
Mob spawn
  └─ MobSpawnHandler: reads state + config
       ├─ DifficultyCurve → HP / damage / speed modifiers
       ├─ Exclusions → skip bosses and configured entities
       ├─ blood moon active → tag (sun immunity)
       └─ EliteMobHandler (elite night + roll)
Dawn (day index changes)
  └─ NightEventHandler: night++, blood moon off, save
Every 20 ticks
  └─ NightBossBar: per-player localized bar
```

## 5. Testing

- **Unit tests** (JUnit 5, 37 tests): curve values and caps, night 1 behavior, event schedule, elite tiers and rolls, blood moon spawn attempts, exclusions, config validation and copying, language resolution, completeness of all 43 language files and placeholder parity, boss bar progress, state day/night boundaries and persistence.
- **Server smoke test**: the mod loads on a Fabric 26.4.1 dev server, initializes with 43 languages, registers commands and starts the overworld.
- **Manual checklist**:
  1. New world → night 1, mobs get the documented bonuses.
  2. `/nightset 10` → elite mobs, blood moon message.
  3. Restart the world → counter persists.
  4. Player death → counter unchanged.
  5. Night 40+ → bonuses hit caps.
  6. Passive mobs and bosses unaffected.
  7. Client with a non-English language receives messages in that language.

## 6. Build

```bash
./gradlew build        # build/libs/nightfall-<version>.jar and sources jar
./gradlew test         # unit tests
./gradlew runClient    # development client
./gradlew runServer    # development server
```

JDK 25 is required. CI runs `./gradlew build` on every push and pull request and publishes the jar on `v*` tags.

## 7. Design decisions and risks

| Risk | Solution |
|---|---|
| API differs between 26.x releases | Keep logic in pure functions, verify signatures against the 26.4.1 jar |
| Mobs with attributes changed by other mods | Additive permanent modifiers instead of overwriting base values |
| Blood moons hurt server performance | Nearby cap, light-level check, 5-second interval, config switches |
| Client does not have the mod | All messages, boss bar and commands are server-driven |
| Per-player language on vanilla clients | Read `ClientInformation.language()` and send literal localized text |
| Nameplates cannot be per-player | Use the server language for elite prefixes |
