# Changelog
All notable changes to Nightfall are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [1.8.1] - 2026-12-30
### Added
- NeoForge 26.4.1 support: `nightfall-1.8.1-neoforge-26.4.1.jar`, built with ModDevGradle against NeoForge 26.4.1.7-beta and Java 25.
- Fabric 1.21.1 support: `nightfall-1.8.1-fabric-1.21.1.jar`, a separate source fork for Minecraft 1.21.1 and Java 21.
- NeoForge 1.21.1 support: `nightfall-1.8.1-neoforge-1.21.1.jar`, sharing the 1.21.1 source fork and built against NeoForge 21.1.269 and Java 21.
- Fabric 1.20.1 support: `nightfall-1.8.1-fabric-1.20.1.jar`, a separate source fork for Minecraft 1.20.1 and Java 17 (Fabric Loader 0.16.14, Fabric API 0.92.13+1.20.1).
- Forge 1.20.1 support: `nightfall-1.8.1-forge-1.20.1.jar`, sharing the 1.20.1 source fork and built with ForgeGradle 7 against Forge 47.4.32 and a Java 17 toolchain.
- Each loader/version pair is its own Gradle project (`neoforge-26.4.1/`, `fabric-1.21.1/`, `neoforge-1.21.1/`, `fabric-1.20.1/`, `forge-1.20.1/`), with its own jar, its own CI job and its own row in the README support table.
- NeoForge jars ship `META-INF/neoforge.mods.toml`, the Forge jar ships `META-INF/mods.toml`, and Fabric jars keep `fabric.mod.json`.
### Changed
- The shared 26.4.1 code is now loader-agnostic: `NightfallMod` no longer implements a Fabric entry point, the Fabric API wiring lives in `dev.fall1ar.nightfall.fabric.FabricEntrypoint` and the client packet receiver in `FabricClientEntrypoint`; NeoForge uses `NeoForgeEntrypoint` and `NeoForgeClientEntrypoint`.
- 1.21.1 API differences handled in the fork: `ResourceLocation` instead of `Identifier`, `MobSpawnType`/`EntityType`, `StringArgumentType` commands, `SavedData.Factory`, `getDayTime()`, `ServerBossEvent(Component, ...)`, the 1.21.1 fog renderer and the 1.21.1 sleep hook.
- 1.20.1 API differences handled in the fork: `PacketByteBuf` networking on Fabric and a `SimpleChannel` message on Forge, NBT-based item names, glint and enchantments instead of `DataComponents`, public `ResourceLocation` constructors, UUID attribute modifiers, `getDataStorage().computeIfAbsent(...)` for saved data, `data/nightfall/advancements/` JSON, `pack_format` 15 and `JAVA_17` mixin configs. The shared sleep-block logic now lives in `NightEventHandler.blockSleepOnEventNight`, called by the Fabric mixin and the Forge event.
- README support table, installation and building sections now cover Fabric and NeoForge on 26.4.1 and 1.21.1, and Fabric and Forge on 1.20.1; `docs/PORTING.md` rewritten with what actually shipped, the 1.20.1 differences and the Forge event mapping.
- GitHub Actions builds and releases each of the six loader/version targets in its own job and attaches all six mod jars (plus their sources jars).
### Notes
- On Minecraft 1.20.1 the server cannot read a player's client language, so `language: "auto"` uses English there; set `language` in `config/nightfall.json` to force one of the 43 bundled languages for chat, boss bar, command feedback and entity nameplates.
- The Forge 1.20.1 jar ships no mixins: sleep blocking, blood-moon sun immunity, the `darkness` spawn rule and the fog visuals are wired through Forge events (`PlayerSleepInBedEvent`, `LivingAttackEvent`, `MobSpawnEvent.SpawnPlacementCheck`/`PositionCheck`, `ViewportEvent.RenderFog`). Blood-moon mobs on Forge ignore attacker-less burning damage while it is daytime and they can see the sky; flames still render. The Forge jar is reobfuscated to SRG by ForgeGradle's renamer.
- The Fabric 1.20.1 project runs Gradle on JDK 21 because Fabric Loom 1.11 requires it, and compiles to Java 17; the Forge 1.20.1 project uses a Java 17 toolchain.
- On Fabric 1.21.1, Fabric API has no "loaded from disk" flag, so Nightfall approximates it from the entity's age (entities loaded from a saved chunk already have a non-zero age); the gameplay effect is unchanged except for the first tick after a chunk loads.

## [1.8.0] - 2026-12-30

### Added

- Config option `preventSleepOnEventNights` (default `true`): players cannot sleep during blood moon or boss nights, so the night cannot be skipped. The bed shows a short action-bar message in the player's language; set it to `false` to allow sleeping again.
- Boss night warning the night before: `Boss night tomorrow` is sent at sunset the evening before a boss night, alongside the existing blood moon warning.
- Four advancements: **Ten Nights** (survive 10 nights), **Blood Moon Survivor** (survive a blood moon), **Herald Slain** (kill the Herald of the Long Night) and **Fifty Nights** (reach night 50). Titles and descriptions are translated in all 43 bundled languages.
- The night's modifier is now shown in the boss bar text, so players joining mid-night can see it without opening `/nightinfo`.
- New message keys localized in all 43 bundled languages: boss night warning, blocked-sleep messages, boss bar modifier text and advancement titles/descriptions.
- Unit tests for event-night detection, the new config option, advancement data files and advancement translations.

### Fixed

- Sleeping through a blood moon or boss night no longer skips the event: sleeping is blocked during event nights by default, and the night still counts as survived only through normal play.
- README no longer claims the client needs nothing installed and sees everything: gameplay, chat, boss bar and commands are server-side, while the fog and darkness visual overlays (and localized advancement names) require Nightfall on the client.

### Changed

- README features, boss bar, sleeping, advancements, configuration and compatibility sections updated for 1.8.0.
- `docs/PORTING.md` support matrix updated for 1.8.0.

### Notes

- This release ships the Fabric 26.4.1 jar only. The NeoForge 26.4.1 port and the Fabric/NeoForge 1.21.1 backport (and 1.20.1 after that) are still tracked in issue #14; see `docs/PORTING.md` for the current blockers.

## [1.7.1] - 2026-12-30

### Fixed

- Creating a world no longer crashes on Fabric 26.4.1 (`Invalid suggestion type` in `CustomSuggestion.castOrThrow`): removed the `/nightprofile` tab-completion lambda, which registered a `SuggestionProvider` that the new command suggestion API rejects during command registration. `/nightprofile` and `/nightprofile <name>` still work as before; only name suggestions are gone.

### Changed

- Build artifacts now include the version, loader and Minecraft version in the filename: `nightfall-<version>-fabric-<minecraft_version>.jar` (for this release `nightfall-1.7.1-fabric-26.4.1.jar`), with the sources jar following the same pattern.

## [1.7.0] - 2026-12-30

### Added

- Support matrix in the README (Minecraft version × loader × status) covering Fabric 26.4.1, NeoForge 26.4.1 and the 1.21.1 Fabric/NeoForge options.
- `docs/PORTING.md`: what is loader-agnostic, what a NeoForge 26.4.1 port needs, what a 1.21.1 backport needs, and the exact blockers.

### Notes

- No NeoForge or 1.21.1 build is shipped in this release. NeoForge 26.4.1 exists only as beta builds (26.4.1.0-beta – 26.4.1.7-beta), the repository has no NeoForge toolchain, and a 1.21.1 backport is a source fork against a different Java version and API surface. Issue #13 stays open until a port compiles and passes tests for that loader and version.

## [1.6.0] - 2026-12-30

### Added

- Config option `bloodMoonMobs`: entity ids that blood moons may spawn, default `minecraft:zombie`, `minecraft:skeleton`, `minecraft:spider`, `minecraft:creeper`.
  - The list is trimmed, lowercased and deduplicated on load; an empty list falls back to the defaults.
  - Ids in `excludedEntities` are skipped, and the Ender Dragon and Wither are never spawned; if everything is excluded it falls back to the non-excluded defaults.
  - Unknown ids and entity types that are not mobs are ignored when spawning.
- Blood moons are explicitly overworld-only: spawns, the horn/particle cue and the red boss bar apply to overworld players only, and players in other dimensions get no announcement or boss bar color.
- Unit tests for spawn list parsing, exclusion filtering, config validation, deep copies and dimension handling.

## [1.5.0] - 2026-12-30

### Added

- World record: `bestNight` in the world state stores the highest night counter the world has ever reached.
  - Updated whenever the counter passes it at dawn; a chat line `New record: N nights survived!` is sent to online players (skipped on night 1 and when `announceInChat` is off).
  - Shown by `/nightinfo` and as a line in `/nightinfo details`.
  - `/nightreset` keeps the record; the new `/nightreset record` wipes it.
  - `NightfallApi.Snapshot` gains `bestNight` and `NightfallApi.getBestNight(server)` reads it directly.
  - Existing saves load with the record set to at least their current night counter.
- New chat and command strings localized in all 43 bundled languages.
- Unit tests for record tracking, keeping it across `/nightreset`, wiping it and passing it again.

## [1.4.0] - 2026-12-30

### Added

- Difficulty profiles: named presets of the curve and caps (`hpPerNight`, `hpCap`, `damagePerNight`, `damageCap`, `speedPerNight`, `speedCap`), `eliteChance` and `bloodMoonSpawnMultiplier`.
  - Built-in presets `chill`, `normal` (matches the previous defaults) and `hardcore`, plus any custom presets added under `profiles` in the config.
  - `/nightprofile <name>` applies a preset to the live values, validates and saves the config; `/nightprofile` with no argument lists the profiles and the active one.
  - `defaultProfile` in the config decides which preset a freshly created config starts with.
  - `/nightinfo details` now shows the active profile, reported as `custom` when the live values match no preset.
- Profile names, command feedback and the details line localized in all 43 bundled languages.
- Unit tests for preset detection, applying presets, custom detection, validation of the profiles map and deep copies.

## [1.3.0] - 2026-12-30

### Added

- Reward scaling so long survival pays off:
  - Hostile mobs killed at night drop extra XP: +5% per night, capped at +100% (`xpBonusEnabled`, `xpBonusPerNight`, `xpBonusCap`).
  - Elites have a 35% chance to drop bonus loot (`eliteLootEnabled`, `eliteLootChance`): enchanted gear (tier and enchantment level grow with the night), a small stack of valuables (iron, gold, emeralds, diamonds from night 20) or a bottle o' enchanting.
  - Surviving a blood moon gives every overworld player Regeneration I and Absorption I for 5 minutes (`bloodMoonSurvivorBuffEnabled`, `bloodMoonSurvivorBuffSeconds`) with a chat line.
- `/nightinfo details` shows the current XP bonus and elite loot chance.
- Translation keys for the blood moon survivor message and the rewards line in all 43 bundled languages.
- Unit tests for XP scaling and caps, elite loot chance, drop kind rolls and config clamping.

## [1.2.0] - 2026-12-30

### Added

- Boss night every 25 nights: a named mini-boss, the Herald of the Long Night, rises near every overworld player at nightfall.
  - A zombie or skeleton (config `bossMob`) scaled to 1.6x with diamond armor, a diamond sword, fire resistance, regeneration, knockback resistance and custom health `(20 + curve bonus) * bossHealthMultiplier`.
  - Its own red boss bar that follows its health and is only shown to players in the same dimension.
  - Drops a named, glinted trophy (a Nightfall Trophy nether star) on death.
  - Its killer gains a permanent +1 max health per boss kill, up to +5, and the kill is counted in the world state.
  - If it is still alive at dawn it vanishes and the night still counts.
- Config options `bossNightEnabled`, `bossNightEveryNights`, `bossHealthMultiplier`, `bossMob`, `bossKillBonusHealth` and `bossKillBonusHealthCap`.
- `/nightinfo` and `/nightinfo details` show boss night status, the next boss night and the number of bosses slain.
- `NightfallApi.Snapshot` gains `bossNight` and `bossKills`; new getters `isBossNight(int)` and `getBossKills(server)`.
- Boss name, trophy, chat lines and command lines localized in all 43 bundled languages.
- Unit tests for the boss schedule, boss health formula, permanent reward cap, boss mob validation and config clamping.

## [1.1.0] - 2026-12-30

### Added

- Night modifiers: every night that is not a blood moon rolls one theme from the night number, so the pick never changes after a restart or `/nightreload`.
  - `fog` — thick fog closes in around players.
  - `darkness` — sky light no longer counts; only torches and other block light keep monsters away.
  - `swift` — hostile mobs move 25% faster on top of the curve.
  - `swarm` — two extra hostile spawn attempts per player every 5 seconds.
  - `armored` — elites are three times as likely.
- The active modifier is announced in chat at sunset and shown by `/nightinfo` and `/nightinfo details`.
- Config options `modifiersEnabled`, `allowedModifiers`, `swiftSpeedBonus`, `armoredEliteMultiplier` and `swarmSpawnMultiplier`.
- `NightfallApi.Snapshot.modifier` and `NightfallApi.modifierId(int)`.
- Translation keys for modifier names and messages in all 43 bundled languages.
- Unit tests for modifier determinism, allowed list, blood moon exclusion and elite chance.

### Changed

- Blood moon spawn logic moved into a shared `HostileSpawner` helper used by both blood moons and swarm nights.
- Fog and darkness visuals are sent to clients that have the mod installed; the gameplay effect of darkness applies on the server even for vanilla clients.

## [1.0.1] - 2026-12-29

### Added

- Minimalist mod icon: a crescent moon and a single small star on a dark night sky, shown in the mod list.

## [1.0.0] - 2026-12-29

First stable release.

### Added

- Elite mobs on every 5th night: 15% spawn chance, tiered armor and swords (leather/stone, iron, diamond), a random potion effect, localized nameplate and particle/sound cue.
- Blood moons on every 10th night: extra hostile spawns around players, sunlight immunity for blood-moon mobs, horn and particle cue, warning on the previous night.
- Per-player boss bar showing the night, event type and night progress.
- Server-side localization in 43 languages for chat messages, boss bar and command feedback, following each player's Minecraft language with English fallback.
- Commands `/nightinfo details`, `/nightadd <n>` and `/nightreload`.
- Configurable command permission level.
- Expanded config: event toggles and intervals, blood moon spawn multiplier and mob cap, boss bar, sounds, particles, language and `excludedEntities`.
- Boss and modded entity exclusions (`Exclusions`).
- Stable public API `NightfallApi` with `Snapshot`.
- Unit tests for curve, schedule, elites, blood moons, exclusions, config, localization and boss bar progress.
- English documentation: README, design, technical architecture, API, roadmap, contributing guide, changelog, issue and pull request templates.
- GitHub Actions workflows for CI builds and tagged releases, release notes configuration and Dependabot.

### Changed

- All project files, comments, logs and metadata are now in English.
- Chat messages are shorter and more minimalistic.
- Version bumped to 1.0.0.
- Config is validated and normalized on load, and new fields are written back to the file.

### Fixed

- Administrative commands now use Fabric's accepted permission predicate (`PermissionProviderCheck`), fixing command registration on startup.

## [0.1.0] - 2026-12-29

### Added

- Per-world night counter stored in `SavedData`.
- Difficulty curve for new hostile mobs: +0.5 HP, +0.25 damage and +0.5% speed per night, capped at +20 HP, +4 damage and +15% speed.
- Sunset chat announcement and optional `countOnlyWhenSleeping`.
- Commands `/nightinfo`, `/nightreset`, `/nightset <n>`.
- JSON config `config/nightfall.json`.
- Initial design, technical and publishing documentation.
