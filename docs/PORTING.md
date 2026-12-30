# Loader and version support

Nightfall 1.8.1 ships six loader/version targets: Fabric and NeoForge on Minecraft 26.4.1, Fabric and NeoForge on Minecraft 1.21.1, and Fabric and Forge on Minecraft 1.20.1. This page records what is supported today, how the repository is laid out, and the porting notes for each version.

## Support matrix

| Minecraft | Loader | Status | Project | Java |
|---|---|---|---|---|
| 26.4.1 | Fabric | Supported (Nightfall 1.0.0 – 1.8.1) | root | 25 |
| 26.4.1 | NeoForge | Supported since 1.8.1 (NeoForge 26.4.1.7-beta) | `neoforge-26.4.1/` | 25 |
| 1.21.1 | Fabric | Supported since 1.8.1 | `fabric-1.21.1/` | 21 |
| 1.21.1 | NeoForge | Supported since 1.8.1 (NeoForge 21.1.269) | `neoforge-1.21.1/` | 21 |
| 1.21.1 | Forge | Not planned | — | — |
| 1.20.1 | Fabric | Supported since 1.8.1 (Fabric Loader 0.16.14, Fabric API 0.92.13+1.20.1) | `fabric-1.20.1/` | 17 |
| 1.20.1 | Forge | Supported since 1.8.1 (Forge 47.4.32) | `forge-1.20.1/` | 17 |

Every jar follows the name `nightfall-<version>-<loader>-<minecraft_version>.jar` and is built by its own CI job:

- `build/libs/nightfall-<version>-fabric-26.4.1.jar`
- `neoforge-26.4.1/build/libs/nightfall-<version>-neoforge-26.4.1.jar`
- `fabric-1.21.1/build/libs/nightfall-<version>-fabric-1.21.1.jar`
- `neoforge-1.21.1/build/libs/nightfall-<version>-neoforge-1.21.1.jar`
- `fabric-1.20.1/build/libs/nightfall-<version>-fabric-1.20.1.jar`
- `forge-1.20.1/build/libs/nightfall-<version>-forge-1.20.1.jar`

Modrinth and CurseForge need one file per loader/version pair with its own game-version tag; do not tag a jar with a Minecraft version or loader it was not built for.

## How the repository is laid out

- **Root project** — loader-agnostic 26.4.1 code in `src/main/java/dev/fall1ar/nightfall/` plus the Fabric entry point in `fabric/` (`FabricEntrypoint`, `FabricClientEntrypoint`) and `src/main/resources/fabric.mod.json`. Built with Fabric Loom.
- **`neoforge-26.4.1/`** — ModDevGradle project against NeoForge 26.4.1.7-beta. It compiles the root `src/main/java` and `src/main/resources` (excluding `fabric/**` and `fabric.mod.json`) and adds `neoforge/NeoForgeEntrypoint`, `neoforge/NeoForgeClientEntrypoint` and `META-INF/neoforge.mods.toml`.
- **`fabric-1.21.1/`** — a self-contained source fork for Minecraft 1.21.1 (Java 21, Mojang mappings, Fabric Loader 0.16.14, Fabric API 0.116.19+1.21.1). It has its own copy of the Java sources, resources and tests.
- **`neoforge-1.21.1/`** — ModDevGradle project against NeoForge 21.1.269. It compiles the `fabric-1.21.1` sources (excluding `fabric/**` and `fabric.mod.json`) and adds its own `neoforge/` entry point and `META-INF/neoforge.mods.toml`.
- **`fabric-1.20.1/`** — a self-contained source fork for Minecraft 1.20.1 (Java 17, Mojang mappings, Fabric Loader 0.16.14, Fabric API 0.92.13+1.20.1, Loom 1.11.8). Loom 1.11 needs JDK 21 to run Gradle; the compiled classes still target Java 17.
- **`forge-1.20.1/`** — ForgeGradle 7 project against Forge 47.4.32 (official mappings, Java 17 toolchain, renamer to SRG). It compiles the `fabric-1.20.1` sources excluding `fabric/**` and `mixin/**`, takes the shared resources without `fabric.mod.json` and the mixin configs, and adds `forge/ForgeEntrypoint`, `forge/ModifierVisualMessage`, `forge/ForgeClientEvents` and `META-INF/mods.toml`.

All six projects run the same 81 JUnit tests.

## Loader-agnostic core

`NightfallMod`, `NightfallConfig`, `NightEventHandler`, `MobSpawnHandler`, `BloodMoonHandler`, `BossNightHandler`, `NightBossBar`, `ModifierEffects`, `LootHandler`, `NightfallState`, `NightCommands`, the advancement helper, the 43 language files and the advancement data files (`data/nightfall/advancement/*.json` on 26.4.1 and 1.21.1, `data/nightfall/advancements/*.json` on 1.20.1) contain no Fabric types. Each loader entry point only translates its own events:

| Behaviour | Fabric | NeoForge | Forge 1.20.1 |
|---|---|---|---|
| Config directory and init | `FabricLoader.getConfigDir()` | `FMLPaths.CONFIGDIR.get()` | `FMLPaths.CONFIGDIR.get()` |
| Server tick | `ServerTickEvents.END_SERVER_TICK` / `END_WORLD_TICK` (26.4.1: `END_LEVEL_TICK`) | `ServerTickEvent.Post` | `TickEvent.ServerTickEvent` and `TickEvent.LevelTickEvent` (phase `END`) |
| Entity joins level | `ServerEntityEvents.ENTITY_LOAD` | `EntityJoinLevelEvent` | `EntityJoinLevelEvent` |
| Living entity dies | `ServerLivingEntityEvents.AFTER_DEATH` | `LivingDeathEvent` | `LivingDeathEvent` |
| Commands | `CommandRegistrationCallback` | `RegisterCommandsEvent` | `RegisterCommandsEvent` |
| Sleep start | `EntitySleepEvents.START_SLEEPING` | `CanPlayerSleepEvent` | `PlayerSleepInBedEvent` |
| Modifier packet (S2C) | `PayloadTypeRegistry` + `ServerPlayNetworking` + `ClientPlayNetworking` | `RegisterPayloadHandlersEvent` + `PacketDistributor.sendToPlayer` | `SimpleChannel` (`nightfall:main`, protocol `1`) + `PacketDistributor.PLAYER` |
| Sleep block, sunlight immunity, darkness spawning, fog | shared mixins (Mojmap) | same shared mixins | Forge events, no mixins (see below) |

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

## Minecraft 1.20.1 differences

The 1.20.1 fork (`fabric-1.20.1/`) changes the following compared with 1.21.1:

- Networking: 1.20.1 has no `CustomPacketPayload`/`PayloadTypeRegistry`. Fabric uses a plain `PacketByteBuf` (`PacketByteBufs.create()`, `ServerPlayNetworking.send(player, ID, buf)` and `ClientPlayNetworking.registerGlobalReceiver(ID, ...)`); Forge uses a `SimpleChannel` message (`ModifierVisualMessage`) with `writeUtf`/`readUtf`.
- Items: no `DataComponents`; item names, glint, enchantments and hide flags use NBT tags, `EnchantmentHelper`, `Enchantments` constants and `HideFlags`. Boss gear is enchanted with `EnchantmentHelper` and named with `setHoverName`.
- `ResourceLocation` has public constructors and no `fromNamespaceAndPath`/`parse` helpers.
- `MobEffects` fields are `MobEffect` values rather than holders; attribute modifiers use UUIDs (`addAttributeModifier(attribute, UUID, amount, operation)`), including the boss scale/health and mob spawn bonuses.
- `SavedData` is stored with `getDataStorage().computeIfAbsent(NightfallState::load, NightfallState::new, "nightfall_state")`.
- Advancement data lives in `data/nightfall/advancements/` (plural) with the 1.20.1 schema (icon is an `item` object, no `sends_telemetry_event`), and `pack.mcmeta` uses `pack_format` 15.
- Mixin configs use `JAVA_17` compatibility.
- `PlayerLanguage` has no server-side client-language API to call on 1.20.1, so `language: "auto"` falls back to English; setting `language` in `config/nightfall.json` picks a bundled language for chat, boss bar, command feedback and entity nameplates.
- The shared sleep-block logic lives in `NightEventHandler.blockSleepOnEventNight(ServerPlayer)`. The Fabric mixin calls it and returns `OTHER_PROBLEM`; the Forge entry point calls it from `PlayerSleepInBedEvent`.
- The 1.20.1 built-in registries require the game bootstrap before any registry lookup, so `BloodMoonHandlerTest` bootstraps the registries in `@BeforeAll`. On Forge, the patched `Bootstrap.bootStrap()` finishes by starting Forge's network handshake, which cannot run in a plain JUnit JVM; the test ignores that tail once the registries are populated.

### Forge 1.20.1: events instead of mixins

The Forge 1.20.1 jar ships no mixins and no refmap. The four behaviours Fabric implements with mixins are wired through Forge events in `ForgeEntrypoint` and `ForgeClientEvents`:

- **Sleep block** — `PlayerSleepInBedEvent` (server side) returns `Player.BedSleepingProblem.OTHER_PROBLEM` after `NightEventHandler.blockSleepOnEventNight` has sent the localized action-bar message.
- **Blood-moon sun immunity** — `LivingAttackEvent` cancels attacker-less `ON_FIRE` damage on tagged mobs while it is daytime and the mob can see the sky. Flames still render; any attacker-less burning damage under those conditions is ignored.
- **Darkness spawn rule** — `MobSpawnEvent.SpawnPlacementCheck` (natural spawns only) and `MobSpawnEvent.PositionCheck` (spawners) deny monster spawns when block light at the position is above 0.
- **Fog and darkness visuals** — `ViewportEvent.RenderFog` clamps the near/far planes and cancels the event; the listener is only registered when `FMLEnvironment.dist == Dist.CLIENT`.

ForgeGradle 7 runs the Minecraft setup (download, decompile, patch, recompile) on the first build of `forge-1.20.1/`, so that build needs network access to `maven.minecraftforge.net` and the Mojang libraries. The renamer task reobfuscates the jar to SRG names and produces `forge-1.20.1/build/libs/nightfall-<version>-forge-1.20.1.jar`; the intermediate `-unobfuscated.jar` is not a release artifact.

## Adding or updating a target

1. Keep the shared code free of loader types; put loader-specific wiring in the loader's entry point package.
2. Give the project its own `build.gradle`, its own `mods.toml` or `fabric.mod.json`, and set `archiveVersion` to `${version}-<loader>-${minecraft_version}`.
3. Add a row to the README support table and this file.
4. Add a job to `.github/workflows/build.yml` and a build job plus artifact to `.github/workflows/release.yml`.
5. Run that project's `build` (which runs the JUnit suite) before claiming the target is supported.
