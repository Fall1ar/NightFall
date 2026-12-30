# Loader and version support

Nightfall ships for Fabric on Minecraft 26.4.1. This page records what is supported today, what a NeoForge port and a 1.21.1 backport would each need, and what currently blocks them.

## Support matrix

| Minecraft | Loader | Status | Notes |
|---|---|---|---|
| 26.4.1 | Fabric | Supported | Nightfall 1.0.0 – 1.8.0, Java 25 |
| 26.4.1 | NeoForge | Not built | NeoForge 26.4.1 exists only as beta builds (26.4.1.0-beta – 26.4.1.7-beta on `maven.neoforged.net`); no NeoForge project or toolchain exists in this repository yet |
| 1.21.1 | Fabric | Not built | Fabric Loader 0.20.1, Intermediary and Yarn 1.21.1+build.3 exist; needs a separate source set against the 1.21.1 API |
| 1.21.1 | NeoForge | Not built | Depends on both the NeoForge port and the 1.21.1 backport |
| 1.21.1 | Forge | Not planned | Forge is not targeted |
| 1.20.1 | Fabric / Forge | Not planned yet | Largest modpack version, but the API gap is larger; only after the 1.21.1 backport |

Modrinth and CurseForge versions follow the same table: each loader/version pair needs its own jar and its own game-version tags. Today only the Fabric 26.4.1 jar is published.

## What is loader-agnostic already

Most of the mod is plain Java with no loader types in the hot path, so it carries over unchanged:

- `DifficultyCurve`, `NightModifier`, `Profiles`, `LootHandler` math, `EliteMobHandler` chance and tier logic, `NightfallState` data model and codec shape, `Messages` and the 43 language files, `Exclusions` id checks, `BloodMoonHandler` spawn-list parsing and dimension checks, the `Advancements` helper and the `data/nightfall/advancement/*.json` files (vanilla advancement data, no loader code).
- `NightfallConfig` is a plain POJO; only `load()`/`save()` touch Fabric's config directory.

## What a NeoForge 26.4.1 port needs

1. **Build**: a second Gradle project using ModDevGradle or NeoGradle against `net.neoforged:neoforge:26.4.1.7-beta` (NeoForge 26.4.1 is beta-only, so the port would ship against a beta loader). The current `build.gradle` is Fabric Loom only.
2. **Entry points**: `NightfallMod` implements Fabric's `ModInitializer`; NeoForge uses `@Mod` with a constructor and the mod event bus. Commands move from `CommandRegistrationCallback` to `RegisterCommandsEvent`, and the permission predicate from `PermissionProviderCheck` to NeoForge's `PermissionAPI`.
3. **Events**: every Fabric API event used by the mod has to be replaced: `ServerTickEvents`, `ServerLivingEntityEvents.AFTER_DEATH`, `ServerPlayConnectionEvents`, `PlayerEvents`, `UseEntityCallback` (if any), `EntitySleepEvents` (the "slept this night" check), plus the payload registration in `PayloadTypeRegistry`/`ServerPlayNetworking` for the fog/darkness visuals.
4. **Mixins**: `MobSunBurnMixin`, `MonsterSpawnMixin`, `ServerPlayerSleepMixin` and `FogRendererMixin` use official Mojang mappings (Mojmap), which NeoForge also uses, but the target descriptors and the mixin config plugin differ (NeoForge ships its own mixin bootstrap and `neoforge.mods.toml`). The sleep hook could alternatively become a NeoForge sleep event instead of a mixin.
5. **Networking**: the `ModifierVisualPayload` S2C packet needs a NeoForge `CustomPacketPayload` with its own codec and `RegisterPayloadHandlersEvent` registration; vanilla clients still need to work without the packet.
6. **Metadata**: `fabric.mod.json` becomes `META-INF/neoforge.mods.toml` with loader version ranges and mod dependencies.
7. **Tests**: the JUnit tests are loader-independent and can be reused as-is once the shared sources are split out.

## What a 1.21.1 backport needs

1. **Toolchain**: Java 21 instead of Java 25, and a source set compiled against 1.21.1 with Yarn or Mojang mappings. The 26.4.1 code uses API that does not exist in 1.21.1, so it is a real fork of the sources, not a version flag.
2. **Renames and API differences** already known from the 26.4.1 code:
   - `Identifier` is `ResourceLocation` in 1.21.1.
   - Commands: `StringArgument.word()` / `StringArgument.getString(...)` do not exist; the 1.21.1 equivalent is `StringArgumentType.word()` with `StringArgumentType.getString(...)`, and the dynamic permission check uses the older `PermissionCheck` / `PermissionProvider` API.
   - Effects and enchantments: `MobEffects` and `Enchantments` are fields, not holders; `new MobEffectInstance(MobEffects.REGENERATION, ...)` and `Enchantment` lookups through `level.registryAccess()` differ.
   - `DataComponents` exists in 1.21.1 but several component names and `ItemStack.set(...)` helpers differ; `EntitySpawnReason` is `EntitySpawnReason` / `MobSpawnType` depending on the exact 1.21.1 API.
   - `ServerLevel.getOverworldClockTime()` does not exist; the overworld `dayTime` from `ServerLevel.getDayTime()` is used instead.
   - `SavedDataType` does not exist; `SavedData.Factory` with a `CompoundTag` codec is used instead.
   - `HostileSpawner.findSpawnPos` and `EntityType.spawn(ServerLevel, BlockPos, EntitySpawnReason)` signatures differ.
   - The sleep-blocking mixin targets `ServerPlayer.startSleepInBed(AbstractBedBlock, BlockState, BedRule, BlockPos)` in 26.4.1; 1.21.1 has a different `startSleepInBed(BlockPos)` signature (or use the Fabric `ALLOW_SLEEPING` / NeoForge sleep event instead). Advancements use `ServerAdvancementManager.get(Identifier)` and `PlayerAdvancements.award(AdvancementHolder, String)`, which map to `getAdvancement(ResourceLocation)` and the same `award` call in 1.21.1.
3. **Client visuals**: the fog mixin targets a different renderer class in 1.21.1.

## Why 1.8.0 does not include the ports

- NeoForge 26.4.1 has only beta builds. A ModDevGradle 2.0.152 scratch project against `net.neoforged:neoforge:26.4.1.7-beta` resolves the plugin and NeoForge artifacts, but building the Minecraft artifacts downloads NeoForge's external tools (`io.codechicken:DiffPatch:2.0.0.36` and `net.neoforged.jst:jst-cli-bundle:2.0.11`) from `maven.neoforged.net`; those downloads failed with truncated responses in the build environment. Beyond the toolchain, a port still needs a second Gradle project, a new entry point, rewrites of every Fabric API hook and the networking layer, and a separate release pipeline.
- A 1.21.1 backport is a source fork against a different Java version and a different API surface (see the list above), not a build flag. A 1.20.1 backport is only planned after 1.21.1.
- The ports stay tracked in issue #14 and remain open until one compiles and passes the test suite for that loader and version.
