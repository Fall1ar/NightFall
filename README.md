# Nightfall

[![Build](https://github.com/Fall1ar/nightfall/actions/workflows/build.yml/badge.svg)](https://github.com/Fall1ar/nightfall/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-26.4.1%20%7C%201.21.1%20%7C%201.20.1-62b47a)
![Fabric](https://img.shields.io/badge/loader-Fabric-dbb86b)
![NeoForge](https://img.shields.io/badge/loader-NeoForge-e07b3c)
![Forge](https://img.shields.io/badge/loader-Forge-1f4e79)
![Java](https://img.shields.io/badge/Java-25%20%7C%2021%20%7C%2017-orange)

**Every survived night makes hostile mobs a little stronger. Day stays vanilla.**

Nightfall is a lightweight mod for Minecraft Java Edition with server-side gameplay and a small optional client side for visuals. It ships for Fabric and NeoForge on 26.4.1 (Java 25) and 1.21.1 (Java 21), and for Fabric and Forge on 1.20.1 (Java 17). Each night you survive raises the health, damage and speed of newly spawned hostile mobs along a clear, capped curve. Every night brings its own modifier, every fifth night is an elite night, every tenth night is a blood moon, and the game tells you exactly what is coming.

## Features

- **Night counter** stored per world; survives restarts and player deaths.
- **Readable difficulty curve** with caps, so late nights stay challenging instead of impossible.
- **Elite nights** every 5 nights: some mobs spawn with armor, a sword, a potion effect and a nameplate.
- **Blood moons** every 10 nights: extra hostile spawns around every player from a configurable mob list, and mobs that do not burn in sunlight.
- **Night modifiers**: one random theme per night (Fog, Darkness, Swift, Swarm, Armored) picked deterministically from the night number, announced at sunset.
- **Boss night** every 25 nights: a named mini-boss with its own boss bar rises near every player, drops a trophy and grants its killer a small permanent max health bonus.
- **Advancements**: survive 10 nights, survive a blood moon, slay the Herald and reach night 50.
- **Rewards that scale**: extra XP from night kills, bonus loot from elites and a short survivor buff after a blood moon.
- **World record**: the highest night reached is tracked separately from the current streak, announced in chat when beaten and shown by `/nightinfo`.
- **Difficulty profiles**: switch the whole curve with one command — `/nightprofile chill`, `normal` or `hardcore` — or edit the presets in the config.
- **Per-player boss bar** showing the current night, tonight's modifier and how much of it is left.
- **Minimal chat messages** at sunset, with a warning the night before a blood moon or a boss night.
- **Event nights cannot be skipped**: sleeping is blocked during blood moons and boss nights by default (`preventSleepOnEventNights`).
- **Localized in 43 languages**: chat, boss bar and command feedback follow each player's Minecraft language setting, with English fallback. On 1.20.1 the server cannot read the client language, so `language` in the config chooses the language there.
- **Server-side gameplay, optional client visuals**: install it on the server; vanilla clients can join and get the full difficulty curve, events, rewards, chat, boss bar and commands. Installing Nightfall on the client adds the fog and darkness visual overlays and localized advancement names.
- **Configurable**: every mechanic has a toggle and tunable values in `config/nightfall.json`.
- **Stable API** for other mods and command blocks via `NightfallApi`.

## Installation

Pick the jar that matches your Minecraft version and loader. Every jar follows the name `nightfall-<version>-<loader>-<minecraft_version>.jar`.

| Minecraft | Loader | Jar | Requirements |
|---|---|---|---|
| 26.4.1 | Fabric | `nightfall-<version>-fabric-26.4.1.jar` | Fabric Loader 0.20.1+, [Fabric API](https://modrinth.com/mod/fabric-api), Java 25 |
| 26.4.1 | NeoForge | `nightfall-<version>-neoforge-26.4.1.jar` | NeoForge 26.4.1.7-beta or newer, Java 25 |
| 1.21.1 | Fabric | `nightfall-<version>-fabric-1.21.1.jar` | Fabric Loader 0.16.14+, Fabric API 0.116.19+1.21.1, Java 21 |
| 1.21.1 | NeoForge | `nightfall-<version>-neoforge-1.21.1.jar` | NeoForge 21.1.269 or newer, Java 21 |
| 1.20.1 | Fabric | `nightfall-<version>-fabric-1.20.1.jar` | Fabric Loader 0.16.14+, Fabric API 0.92.13+1.20.1, Java 17 |
| 1.20.1 | Forge | `nightfall-<version>-forge-1.20.1.jar` | Forge 47.4.32 or newer for 1.20.1, Java 17 |

1. Install Fabric Loader, NeoForge or Forge for your Minecraft version on your server (and client, if you play singleplayer).
2. Put the matching Nightfall jar into the `mods/` folder; on Fabric, add [Fabric API](https://modrinth.com/mod/fabric-api) as well.
3. Start the game or server. The config file is created at `config/nightfall.json`.

Nightfall's gameplay runs on the server: players joining a server do not need the mod to play. Installing it on a client enables the fog and darkness visual overlays and localized advancement names; in singleplayer the client also hosts the integrated server, so the mod is required there.

## How it works

Bonuses are applied to hostile mobs at spawn time. Mobs already in the world are left untouched. The formula uses the current night number `n`:

| Stat | Per night | Cap | Formula |
|---|---|---|---|
| Max health | +0.5 HP | +20 HP | `min(n * 0.5, 20)` |
| Attack damage | +0.25 | +4.0 | `min(n * 0.25, 4.0)` |
| Movement speed | +0.5% | +15% | `min(n * 0.005, 0.15)` |

Examples: night 1 gives +0.5 HP, +0.25 damage and +0.5% speed; night 10 gives +5 HP, +2.5 damage and +5% speed; night 40 reaches the health and speed caps; damage reaches its cap on night 16.

**Elite nights** (every 5 nights by default): each newly spawned hostile mob has a 15% chance to become elite. Elites wear armor and carry a sword that improve with the night number (leather/stone before night 15, iron from night 15, diamond from night 30), get one of Speed, Fire Resistance or Regeneration, a localized nameplate prefix and a particle/sound cue.

**Blood moons** (every 10 nights by default): the night starts with a horn and particles, extra hostile mobs spawn around players every 5 seconds up to a configurable nearby cap, and mobs spawned during the blood moon are immune to sunlight. Players are warned the night before. Blood moons only happen in the overworld: spawns, the horn/particle cue and the red boss bar apply to players in the overworld, while players in the Nether, the End or a custom dimension see no blood moon announcement and get no red boss bar. The spawned mobs come from `bloodMoonMobs` (default zombie, skeleton, spider, creeper); ids listed in `excludedEntities` are skipped, and the Ender Dragon and Wither are never spawned. If the list ends up empty or contains only excluded ids, it falls back to the default mobs that are not excluded.

**Boss night** (every 25 nights by default): a named mini-boss, the Herald of the Long Night, rises near every overworld player at nightfall. Players are warned the night before. It is an enlarged (1.6x) zombie or skeleton with diamond armor and sword, fire resistance, regeneration, knockback resistance and custom health `(20 + curve bonus) * bossHealthMultiplier` (130 HP on night 25 with defaults). It has its own red boss bar, visible only to players in its dimension. Killing it drops a Nightfall Trophy (a named, glinted nether star), counts the kill in the world state and gives the killer a permanent +1 max health per kill up to +5. If it is still alive at dawn it vanishes and the night still counts. Set `bossMob` to `minecraft:skeleton` for a skeleton boss instead of the default zombie.

**Sleeping on event nights**: with `preventSleepOnEventNights` on (the default), trying to sleep during a blood moon or a boss night fails with a short message in the action bar, so the night cannot be skipped. Setting it to `false` allows sleeping again; the night still counts unless `countOnlyWhenSleeping` is on.

**Rewards**: hostile mobs killed at night drop extra XP — +5% per night, capped at +100% (reached on night 20). Elites have a 35% chance to drop bonus loot: an enchanted sword, bow or armor piece (tier and enchantment level grow with the night), a small stack of iron, gold or emeralds (diamonds from night 20) or a bottle o' enchanting. Surviving a blood moon gives every overworld player Regeneration I and Absorption I for 5 minutes. Every reward has its own toggle and value in the config.

**Night modifiers**: every night except a blood moon gets one modifier, chosen by a stable hash of the night number, so it is the same after a restart and after `/nightreload`. It is announced in chat at sunset, shown in the boss bar and listed by `/nightinfo`.

| Modifier | Effect | Config |
|---|---|---|
| `fog` | Thick fog closes in around players | — |
| `darkness` | Sky light does not count for monster spawns; only block light does | — |
| `swift` | Hostile mobs get an extra +25% movement speed | `swiftSpeedBonus` |
| `swarm` | Two extra hostile spawn attempts per player every 5 seconds | `swarmSpawnMultiplier` |
| `armored` | Elite chance is multiplied by 3, and armored nights can roll elites even when it is not an elite night | `armoredEliteMultiplier` |

Blood moon nights never get a modifier, so the two events cannot stack. `allowedModifiers` limits the pool (empty means all five), and `modifiersEnabled: false` turns modifiers off. Fog and darkness visuals are drawn by the client part of the mod; vanilla clients still get the gameplay effect of `darkness` from the server but see no fog.

**World record**: every world keeps a record of the highest night counter it has ever reached. When the counter passes it at dawn, chat shows `New record: N nights survived!` (silent on night 1 and when `announceInChat` is off). The record is shown by `/nightinfo` and `/nightinfo details`; `/nightreset` clears the streak but keeps the record, and `/nightreset record` wipes it.
**Difficulty profiles**: a profile is a saved preset of `hpPerNight`, `hpCap`, `damagePerNight`, `damageCap`, `speedPerNight`, `speedCap`, `eliteChance` and `bloodMoonSpawnMultiplier`. Three come built in:

| Profile | HP / night (cap) | Damage / night (cap) | Speed / night (cap) | Elite chance | Blood moon spawns |
|---|---|---|---|---|---|
| `chill` | 0.25 (10) | 0.1 (2) | 0.0025 (0.08) | 0.08 | 1.0x |
| `normal` (default) | 0.5 (20) | 0.25 (4) | 0.005 (0.15) | 0.15 | 2.0x |
| `hardcore` | 0.75 (40) | 0.4 (8) | 0.0075 (0.25) | 0.25 | 3.0x |

`/nightprofile <name>` copies the preset into the live config values and saves the file; `/nightprofile` with no argument lists the available profiles and the active one. `/nightinfo details` shows the active profile, which reads `custom` once the live values no longer match any preset. Add your own presets under `profiles` in the config, and set `defaultProfile` to the preset a brand-new world starts with.
**Boss bar**: shows the night number, tonight's modifier and progress through the night, colored purple for a normal night, yellow for an elite night and red for a blood moon.

**Advancements**: four data-driven advancements track progress: **Ten Nights** (survive 10 nights, the root), **Blood Moon Survivor** (survive a blood moon), **Herald Slain** (kill the Herald of the Long Night) and **Fifty Nights** (reach night 50). Titles and descriptions are translated in all 43 bundled languages; because the advancement screen is drawn by the client, localized names need Nightfall installed on the client.

## Commands

| Command | Description | Permission |
|---|---|---|
| `/nightinfo` | Current night, active bonuses, tonight's modifier, boss night marker and the world record | Everyone |
| `/nightinfo details` | Bonuses, record, profile, rewards, modifier, next elite, blood moon and boss nights, bosses slain, excluded entity count, language | Everyone |
| `/nightreset` | Reset the night counter to 0 (the record is kept) | Configurable, default level 2 (gamemasters/ops) |
| `/nightreset record` | Wipe the world record | Configurable, default level 2 (gamemasters/ops) |
| `/nightset <n>` | Set the night number | Configurable, default level 2 |
| `/nightadd <n>` | Add nights to the counter | Configurable, default level 2 |
| `/nightreload` | Reload `config/nightfall.json` | Configurable, default level 2 |
| `/nightprofile [<name>]` | Apply a difficulty profile, or list the profiles and the active one | Configurable, default level 2 |

The required permission level for administrative commands is set by `commandPermissionLevel` (0–4) and takes effect after `/nightreload`.

## Configuration

`config/nightfall.json` is created on first start. Defaults:

```json
{
  "enabled": true,
  "countOnlyWhenSleeping": false,
  "preventSleepOnEventNights": true,
  "hpPerNight": 0.5,
  "hpCap": 20.0,
  "damagePerNight": 0.25,
  "damageCap": 4.0,
  "speedPerNight": 0.005,
  "speedCap": 0.15,
  "announceInChat": true,
  "eliteMobsEnabled": true,
  "eliteEveryNights": 5,
  "eliteChance": 0.15,
  "bloodMoonEnabled": true,
  "bloodMoonEveryNights": 10,
  "bloodMoonSpawnMultiplier": 2.0,
  "bloodMoonMobCap": 40,
  "bloodMoonMobsDontBurn": true,
  "bloodMoonMobs": ["minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:creeper"],
  "bossNightEnabled": true,
  "bossNightEveryNights": 25,
  "bossHealthMultiplier": 4.0,
  "bossMob": "minecraft:zombie",
  "bossKillBonusHealth": 1.0,
  "bossKillBonusHealthCap": 5.0,
  "xpBonusEnabled": true,
  "xpBonusPerNight": 0.05,
  "xpBonusCap": 1.0,
  "eliteLootEnabled": true,
  "eliteLootChance": 0.35,
  "bloodMoonSurvivorBuffEnabled": true,
  "bloodMoonSurvivorBuffSeconds": 300,
  "modifiersEnabled": true,
  "allowedModifiers": [],
  "swiftSpeedBonus": 0.25,
  "armoredEliteMultiplier": 3.0,
  "swarmSpawnMultiplier": 2.0,
  "bossBarEnabled": true,
  "bossBarOnlyAtNight": true,
  "soundsEnabled": true,
  "particlesEnabled": true,
  "language": "auto",
  "excludedEntities": [
    "minecraft:ender_dragon",
    "minecraft:wither"
  ],
  "commandPermissionLevel": 2,
  "defaultProfile": "normal",
  "profiles": {
    "chill": {
      "hpPerNight": 0.25,
      "hpCap": 10.0,
      "damagePerNight": 0.1,
      "damageCap": 2.0,
      "speedPerNight": 0.0025,
      "speedCap": 0.08,
      "eliteChance": 0.08,
      "bloodMoonSpawnMultiplier": 1.0
    },
    "normal": {
      "hpPerNight": 0.5,
      "hpCap": 20.0,
      "damagePerNight": 0.25,
      "damageCap": 4.0,
      "speedPerNight": 0.005,
      "speedCap": 0.15,
      "eliteChance": 0.15,
      "bloodMoonSpawnMultiplier": 2.0
    },
    "hardcore": {
      "hpPerNight": 0.75,
      "hpCap": 40.0,
      "damagePerNight": 0.4,
      "damageCap": 8.0,
      "speedPerNight": 0.0075,
      "speedCap": 0.25,
      "eliteChance": 0.25,
      "bloodMoonSpawnMultiplier": 3.0
    }
  }
}
```

- `countOnlyWhenSleeping`: when `true`, a night only counts if at least one player slept through it.
- `preventSleepOnEventNights`: when `true` (default), players cannot sleep during blood moon or boss nights. Set to `false` to let players sleep through them.
- `bloodMoonSpawnMultiplier`: extra spawn attempts per player every 5 seconds (2.0 = two attempts).
- `bloodMoonMobCap`: maximum nearby monsters around a player during a blood moon (0 disables the cap).
- `bloodMoonMobs`: entity ids blood moons may spawn (default `minecraft:zombie`, `minecraft:skeleton`, `minecraft:spider`, `minecraft:creeper`). Entries are trimmed and lowercased, duplicates are dropped, unknown or non-mob ids are ignored at spawn time, and anything in `excludedEntities` is skipped.
- `bossMob`: `minecraft:zombie` or `minecraft:skeleton`; any other value falls back to a zombie.
- `bossKillBonusHealth` / `bossKillBonusHealthCap`: permanent max health the boss killer gains per kill and the total cap (0 disables the reward).
- `xpBonusPerNight` / `xpBonusCap`: extra XP fraction per night (0.05 = +5%) and its cap (1.0 = +100%).
- `eliteLootChance`: chance (0–1) that an elite drops bonus loot on death.
- `bloodMoonSurvivorBuffSeconds`: length of the Regeneration + Absorption buff after surviving a blood moon (0 disables it).
- `allowedModifiers`: modifier ids that may be picked (`fog`, `darkness`, `swift`, `swarm`, `armored`); an empty list allows all of them.
- `language`: `"auto"` follows each player's Minecraft language. Set a language code such as `"en_us"` to force one language for all server-side messages and entity nameplates. On Minecraft 1.20.1 the server cannot read a player's client language, so `"auto"` falls back to English there and setting a language code is the way to pick one.
- `excludedEntities`: entity ids that never receive bonuses or elite status. The Ender Dragon and Wither are always excluded in code as well.
- `defaultProfile`: profile applied when the config file is first created (default `normal`). Changing it later does not touch existing values; use `/nightprofile` for that.
- `profiles`: named presets used by `/nightprofile`. The three built-in names are always available even if you remove them from the file; keys are lowercased, and out-of-range values are clamped like the main options.

## Languages

Chat announcements, the boss bar and command feedback are sent in the player's own Minecraft language, resolved server-side from the mod jar. Advancement titles and descriptions use the same language files on the client. Unknown or unsupported languages fall back to English. Minecraft 1.20.1 has no server-side API for a player's client language, so on the 1.20.1 jars `language: "auto"` uses English; set `language` in the config to force one of the bundled languages there.

Bundled languages (43): English (`en_us`), Russian (`ru_ru`), Ukrainian (`uk_ua`), Belarusian (`be_by`), Spanish (`es_es`), Chinese Simplified (`zh_cn`), Chinese Traditional (`zh_tw`), Japanese (`ja_jp`), Korean (`ko_kr`), German (`de_de`), French (`fr_fr`), Italian (`it_it`), Portuguese (`pt_br`), Dutch (`nl_nl`), Swedish (`sv_se`), Danish (`da_dk`), Norwegian (`nb_no`), Finnish (`fi_fi`), Polish (`pl_pl`), Czech (`cs_cz`), Slovak (`sk_sk`), Hungarian (`hu_hu`), Romanian (`ro_ro`), Bulgarian (`bg_bg`), Greek (`el_gr`), Turkish (`tr_tr`), Arabic (`ar_sa`), Hebrew (`he_il`), Hindi (`hi_in`), Indonesian (`id_id`), Vietnamese (`vi_vn`), Thai (`th_th`), Malay (`ms_my`), Kazakh (`kk_kz`), Uzbek (`uz_uz`), Georgian (`ka_ge`), Persian (`fa_ir`), Croatian (`hr_hr`), Serbian (`sr_rs`), Lithuanian (`lt_lt`), Latvian (`lv_lv`), Estonian (`et_ee`), Slovenian (`sl_si`).

Regional variants map to the closest bundled language (for example `en_gb` → `en_us`, `es_mx` → `es_es`, `zh_hk` → `zh_tw`, `pt_pt` → `pt_br`). Elite mob nameplates are shared entity names, so they use the server language (English unless `language` is forced).

## Compatibility

| Minecraft | Loader | Status | Jar |
|---|---|---|---|
| 26.4.1 | Fabric | Supported (Nightfall 1.0.0 – 1.8.1, Java 25) | `nightfall-<version>-fabric-26.4.1.jar` |
| 26.4.1 | NeoForge | Supported since 1.8.1 (NeoForge 26.4.1.7-beta, Java 25) | `nightfall-<version>-neoforge-26.4.1.jar` |
| 1.21.1 | Fabric | Supported since 1.8.1 (Java 21) | `nightfall-<version>-fabric-1.21.1.jar` |
| 1.21.1 | NeoForge | Supported since 1.8.1 (NeoForge 21.1.269, Java 21) | `nightfall-<version>-neoforge-1.21.1.jar` |
| 1.21.1 | Forge | Not planned | — |
| 1.20.1 | Fabric | Supported since 1.8.1 (Fabric Loader 0.16.14, Fabric API 0.92.13+1.20.1, Java 17) | `nightfall-<version>-fabric-1.20.1.jar` |
| 1.20.1 | Forge | Supported since 1.8.1 (Forge 47.4.32, Java 17) | `nightfall-<version>-forge-1.20.1.jar` |

Each loader/version pair ships its own jar and needs its own game-version tags on Modrinth and CurseForge. See [docs/PORTING.md](docs/PORTING.md) for how the ports are organised.

- Affects any hostile mob that uses standard attack damage and movement speed attributes, including modded mobs.
- Never affects passive mobs or bosses; add modded bosses to `excludedEntities`.
- Works in multiplayer; state is stored per world and messages are per player.
- No mixins are required for difficulty scaling. On Fabric and NeoForge, small mixins make blood-moon mobs immune to sunlight, let the `darkness` modifier ignore sky light and block sleep on event nights, and a client-only mixin draws the `fog` and `darkness` visuals. The Forge 1.20.1 jar ships no mixins: the same behaviours are wired through Forge events (cancelling daylight burning damage, a spawn placement/position check, the sleep-in-bed event and the viewport fog event).

## API

Other mods can read Nightfall state through `dev.fall1ar.nightfall.api.NightfallApi`:

```java
NightfallApi.Snapshot snapshot = NightfallApi.snapshot(server);
int survived = snapshot.survivedNights();
int night = snapshot.currentNight();
boolean bloodMoon = snapshot.bloodMoonActive();
double hpBonus = snapshot.hpBonus();
String modifier = snapshot.modifier();
boolean bossNight = snapshot.bossNight();
int bossKills = snapshot.bossKills();
```

See [docs/API.md](docs/API.md) for the full list of methods.

## Building

Each loader/version pair is its own Gradle project. The 26.4.1 targets use Java 25 and the 1.21.1 targets use Java 21. The 1.20.1 targets compile to Java 17; the Fabric 1.20.1 project runs Gradle on JDK 21 because Fabric Loom 1.11 requires it.

```bash
# Fabric 26.4.1 (root project, Java 25)
./gradlew build                     # jar and sources jar in build/libs/
./gradlew test                      # unit tests
./gradlew runServer                 # development server
./gradlew runClient                 # development client

# NeoForge 26.4.1 (Java 25)
./gradlew -p neoforge-26.4.1 build

# Fabric 1.21.1 (Java 21)
./gradlew -p fabric-1.21.1 build

# NeoForge 1.21.1 (Java 21, shares the 1.21.1 source fork)
./gradlew -p neoforge-1.21.1 build

# Fabric 1.20.1 (Java 21 runtime for Gradle/Loom, compiles to Java 17)
./gradlew -p fabric-1.20.1 build

# Forge 1.20.1 (Java 17, shares the 1.20.1 source fork)
./gradlew -p forge-1.20.1 build
```

The root project holds the loader-agnostic 26.4.1 code plus the Fabric entry point (`dev.fall1ar.nightfall.fabric`); `neoforge-26.4.1/` compiles the same sources with a NeoForge entry point. `fabric-1.21.1/` is the 1.21.1 source fork, and `neoforge-1.21.1/` compiles that fork with a NeoForge entry point. `fabric-1.20.1/` is the 1.20.1 source fork, and `forge-1.20.1/` compiles that fork with a Forge entry point and ForgeGradle. Each project runs the same JUnit suite.

## Documentation

- [docs/API.md](docs/API.md) — public state API
- [docs/PORTING.md](docs/PORTING.md) — loader and Minecraft version support, porting notes
- [CHANGELOG.md](CHANGELOG.md) — version history
- [CONTRIBUTING.md](CONTRIBUTING.md) — how to contribute

## License

MIT — see [LICENSE](LICENSE).
