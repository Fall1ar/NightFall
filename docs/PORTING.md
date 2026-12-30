# Loader and version support

Nightfall 1.8.1 ships four loader/version targets: Fabric and NeoForge on Minecraft 26.4.1, and Fabric and NeoForge on Minecraft 1.21.1. This page records what is supported today, how the repository is laid out, and what is still open.

## Support matrix

| Minecraft | Loader | Status | Project | Java |
|---|---|---|---|---|
| 26.4.1 | Fabric | Supported (Nightfall 1.0.0 – 1.8.1) | root | 25 |
| 26.4.1 | NeoForge | Supported since 1.8.1 (NeoForge 26.4.1.7-beta) | `neoforge-26.4.1/` | 25 |
| 1.21.1 | Fabric | Supported since 1.8.1 | `fabric-1.21.1/` | 21 |
| 1.21.1 | NeoForge | Supported since 1.8.1 (NeoForge 21.1.269) | `neoforge-1.21.1/` | 21 |
| 1.21.1 | Forge | Not planned | — | — |
| 1.20.1 | Legacy Fabric / Forge | Not built yet | — | 17 |

Every jar follows the name `nightfall-<version>-<loader>-<minecraft_version>.jar` and is built by its own CI job:

- `build/libs/nightfall-<version>-fabric-26.4.1.jar`
- `neoforge-26.4.1/build/libs/nightfall-<version>-neoforge-26.4.1.jar`
- `fabric-1.21.1/build/libs/nightfall-<version>-fabric-1.21.1.jar`
- `neoforge-1.21.1/build/libs/nightfall-<version>-neoforge-1.21.1.jar`

Modrinth and CurseForge need one file per loader/version pair with its own game-version tag; do not tag a jar with a Minecraft version or loader it was not built for.

## How the repository is laid out

- **Root project** — loader-agnostic 26.4.1 code in `src/main/java/dev/fall1ar/nightfall/` plus the Fabric entry point in `fabric/` (`FabricEntrypoint`, `FabricClientEntrypoint`) and `src/main/resources/fabric.mod.json`. Built with Fabric Loom.
- **`neoforge-26.4.1/`** — ModDevGradle project against NeoForge 26.4.1.7-beta. It compiles the root `src/main/java` and `src/main/resources` (excluding `fabric/**` and `fabric.mod.json`) and adds `neoforge/NeoForgeEntrypoint`, `neoforge/NeoForgeClientEntrypoint` and `META-INF/neoforge.mods.toml`.
- **`fabric-1.21.1/`** — a self-contained source fork for Minecraft 1.21.1 (Java 21, Mojang mappings, Fabric Loader 0.16.14, Fabric API 0.116.19+1.21.1). It has its own copy of the Java sources, resources and tests.
- **`neoforge-1.21.1/`** — ModDevGradle project against NeoForge 21.1.269. It compiles the `fabric-1.21.1` sources (excluding `fabric/**` and `fabric.mod.json`) and adds its own `neoforge/` entry point and `META-INF/neoforge.mods.toml`.

All four projects run the same 81 JUnit tests.

## Loader-agnostic core

`NightfallMod`, `NightfallConfig`, `NightEventHandler`, `MobSpawnHandler`, `BloodMoonHandler`, `BossNightHandler`, `NightBossBar`, `ModifierEffects`, `LootHandler`, `NightfallState`, `NightCommands`, the advancement helper, the 43 language files and the `data/nightfall/advancement/*.json` files contain no Fabric types. Each loader entry point only translates its own events:

| Behaviour | Fabric | NeoForge |
|---|---|---|
| Config directory and init | `FabricLoader.getConfigDir()` | `FMLPaths.CONFIGDIR.get()` |
| Server tick | `ServerTickEvents.END_SERVER_TICK` / `END_WORLD_TICK` (26.4.1: `END_LEVEL_TICK`) | `ServerTickEvent.Post` |
| Entity joins level | `ServerEntityEvents.ENTITY_LOAD` | `EntityJoinLevelEvent` |
| Living entity dies | `ServerLivingEntityEvents.AFTER_DEATH` | `LivingDeathEvent` |
| Commands | `CommandRegistrationCallback` | `RegisterCommandsEvent` |
| Sleep start | `EntitySleepEvents.START_SLEEPING` | `CanPlayerSleepEvent` |
| Modifier packet (S2C) | `PayloadTypeRegistry` + `ServerPlayNetworking` + `ClientPlayNetworking` | `RegisterPayloadHandlersEvent` + `PacketDistributor.sendToPlayer` |
| Sleep block, sunlight immunity, darkness spawning, fog | shared mixins (Mojmap) | same shared mixins |

On NeoForge the sleep block itself is done by the shared `ServerPlayerSleepMixin`; the `CanPlayerSleepEvent` listener only reports that the player started sleeping when the vanilla check passed.

## Minecraft 1.21.1 differences

The 1.21.1 fork changes the following compared with 26.4.1:

- `Identifier` is `ResourceLocation`, `EntitySpawnReason` is `MobSpawnType`, `EntityTypes` is `EntityType`, `entityTags()` is `getTags()`, `getOverworldClockTime()` is `getDayTime()`.
- Commands use `StringArgumentType` and `IntegerArgumentType` with `CommandSourceStack.hasPermission(int)`.
- `SavedData` uses `SavedData.Factory` and `save(CompoundTag, HolderLookup.Provider)` instead of `SavedDataType`.
- `MobEffects` fields are `Holder<MobEffect>` (`MOVEMENT_SPEED` instead of `SPEED`), `ServerBossEvent` takes `(Component, BossBarColor, BossBarOverlay)` without a UUID, and `Entity.spawnAtLocation` takes only the `ItemStack`.
- `EntityType.create(Level)` replaces `create(ServerLevel, MobSpawnType)`.
- The sleep mixin targets `ServerPlayer.startSleepInBed(BlockPos)`. Because 1.21.1's `BedSleepingProblem` is an enum without a custom-message constructor, the mixin sends the localized block message itself and then returns `OTHER_PROBLEM`.
- The fog mixin targets `net.minecraft.client.renderer.FogRenderer.setupFog(Camera, FogMode, float, boolean, float)` and adjusts `RenderSystem` shader fog start/end.
- Mixin configs use `JAVA_21` compatibility.

One behavioural note on Fabric 1.21.1: Fabric API 1.21.1 has no `EntityLoadData` flag, so `FabricEntrypoint` approximates "loaded from disk" with `entity.tickCount > 0` (entities restored from a saved chunk already have a non-zero age, freshly spawned mobs start at 0). NeoForge 1.21.1 uses `EntityJoinLevelEvent.loadedFromDisk()` and does not need the approximation.

## What is still open: 1.20.1

The 1.20.1 backport (Legacy Fabric and Forge) is not part of 1.8.1 and stays tracked in issue #15 (with #14 open until it lands). It is a third source fork, not a build flag, because the API gap is larger than between 26.4.1 and 1.21.1:

- Networking: 1.20.1 Fabric API has no `CustomPacketPayload`/`PayloadTypeRegistry`; packets use `FabricPacket`/`PacketByteBuf`, and Forge uses `SimpleChannel`.
- Items: no `DataComponents`; item names, glint and enchantments use NBT tags and `EnchantmentHelper`.
- `ResourceLocation` has public constructors and no `fromNamespaceAndPath`/`parse` helpers.
- `MobEffects` fields are `MobEffect` values rather than holders, and `SavedData` uses `save(CompoundTag)` with a different `DimensionDataStorage` API.
- Advancement data lives in `data/<namespace>/advancements/` (plural) with the 1.20.1 JSON schema.
- Two more toolchains: Legacy Fabric (Loom with the Legacy Fabric API) and ForgeGradle for Forge 47.x, both on Java 17.

## Adding or updating a target

1. Keep the shared code free of loader types; put loader-specific wiring in the loader's entry point package.
2. Give the project its own `build.gradle`, its own `mods.toml` or `fabric.mod.json`, and set `archiveVersion` to `${version}-<loader>-${minecraft_version}`.
3. Add a row to the README support table and this file.
4. Add a job to `.github/workflows/build.yml` and a build job plus artifact to `.github/workflows/release.yml`.
5. Run that project's `build` (which runs the JUnit suite) before claiming the target is supported.
