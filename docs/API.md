# Nightfall API

`dev.fall1ar.nightfall.api.NightfallApi` is the supported way for other mods to read Nightfall state. The methods are kept source-compatible within the 1.x line.

All methods are static and take a `MinecraftServer`.

## Snapshot

```java
NightfallApi.Snapshot snapshot = NightfallApi.snapshot(server);
```

`Snapshot` is an immutable record with these components:

| Component | Type | Meaning |
|---|---|---|
| `enabled` | `boolean` | Whether Nightfall is enabled in the config |
| `survivedNights` | `int` | Nights survived so far |
| `currentNight` | `int` | Night number used for bonuses right now |
| `night` | `boolean` | Whether it is night in the overworld |
| `bloodMoonActive` | `boolean` | Whether a blood moon is running |
| `bloodMoonNight` | `boolean` | Whether the current night is a blood moon night |
| `eliteNight` | `boolean` | Whether the current night is an elite night |
| `bossNight` | `boolean` | Whether the current night is a boss night |
| `hpBonus` | `double` | Current max health bonus |
| `damageBonus` | `double` | Current attack damage bonus |
| `speedBonus` | `double` | Current movement speed bonus fraction |
| `modifier` | `String` | Id of tonight's modifier (`fog`, `darkness`, `swift`, `swarm`, `armored`), or `""` when none applies |
| `bossKills` | `int` | Number of bosses slain in this world |
| `bestNight` | `int` | Highest night counter this world has ever reached (the world record) |

## Getters

```java
int survived = NightfallApi.getSurvivedNights(server);
int night = NightfallApi.getCurrentNight(server);
boolean isNight = NightfallApi.isNight(server);
boolean bloodMoon = NightfallApi.isBloodMoonActive(server);

boolean eliteNight = NightfallApi.isEliteNight(10);
boolean bossNight = NightfallApi.isBossNight(25);
int bossKills = NightfallApi.getBossKills(server);
int bestNight = NightfallApi.getBestNight(server);
boolean bloodMoonNight = NightfallApi.isBloodMoonNight(10);
double hp = NightfallApi.hpBonus(10);
double damage = NightfallApi.damageBonus(10);
double speed = NightfallApi.speedBonus(10);
String modifier = NightfallApi.modifierId(10);
```

- `getSurvivedNights(server)` — number of nights survived so far (0 before the first dawn).
- `getCurrentNight(server)` — night number used for bonuses (the next night during the day).
- `isNight(server)` — whether it is night in the overworld.
- `isBloodMoonActive(server)` — whether a blood moon is currently running.
- `isEliteNight(int night)` / `isBloodMoonNight(int night)` / `isBossNight(int night)` — event schedule checks using the current config.
- `getBossKills(server)` — number of bosses slain in this world.
- `getBestNight(server)` — highest night counter the world has ever reached; kept by `/nightreset`, wiped by `/nightreset record`.
- `hpBonus(int night)` / `damageBonus(int night)` / `speedBonus(int night)` — bonus values for a night using the current config.
- `modifierId(int night)` — id of the night modifier for that night, or `""` when modifiers are disabled or the night is a blood moon.

The API reads the live reloadable config, so values change after `/nightreload` or a config reload.
