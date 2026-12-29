# Nightfall — Design

## 1. Idea

**Nightfall** is a Minecraft Java Edition (Fabric) mod that turns survival into a race against time. Every survived night makes hostile mobs a little stronger. The day stays vanilla: build, craft, recover, prepare. At night the world tests how ready you are.

This is not a hardcore mode and not "mobs from hell". It is a **clear, readable curve** that does not kill the player on night 5 and does not turn night 50 into endless hell. The player always knows which night it is and what is coming.

### Tone and promise

- "Night 1 is normal. Night 7 already bites. Night 30 — you prepared or you did not."
- Every sunset sends a short chat message; every tenth sunset is an event.
- No hidden mechanics. Everything that happens is explained by a message.

### Difference from similar mods

| Mod | Problem | Our difference |
|---|---|---|
| New Challenge | Very few downloads, requires another engine, random buffs without a curve | Own clean curve, no dependencies, understandable to the player |
| Nightmare | Stuck on 1.21.4 | 26.4.1 from day one |
| More Danger | Only 26.3, manual settings, not about escalation | Automatic escalation, minimal settings |
| Undead Nights | Zombie hordes only | All hostile mobs, one shared system |

## 2. Core mechanics

### 2.1 Night counter

- Stored per world (`SavedData` / world NBT); each world has its own value.
- Increases by 1 at each dawn if the night was survived (see 2.2).
- Starts at 0. The first night is night 1.
- Not reset when a player dies. Reset only with `/nightreset`.

### 2.2 What counts as a "survived night"

By default a night counts when it changes to day, even if nobody slept, so players cannot skip nights by staying awake. With `countOnlyWhenSleeping = true`, a night only counts if at least one player slept through it. The sleep flag is set when a player starts sleeping at night in the overworld.

### 2.3 Difficulty curve

All bonuses apply to **new** hostile mobs at spawn time. Mobs already in the world are unchanged, which avoids surprises and bugs.

**Base growth (every night):**

| Stat | Per night | Cap |
|---|---|---|
| Max health | +0.5 HP | +20 HP |
| Attack damage | +0.25 | +4.0 |
| Movement speed | +0.5% | +15% |

Formulas:

```
hp_bonus(n)      = min(n * 0.5, 20.0)
damage_bonus(n)  = min(n * 0.25, 4.0)
speed_bonus(n)   = min(n * 0.005, 0.15)   // multiplier on base speed
```

where `n` is the night number.

**Examples:**

| Night | HP | Damage | Speed |
|---|---|---|---|
| 1 | +0.5 | +0.25 | +0.5% |
| 5 | +2.5 | +1.25 | +2.5% |
| 10 | +5.0 | +2.5 | +5% |
| 20 | +10.0 | +4.0 (cap) | +10% |
| 40 | +20.0 (cap) | +4.0 | +15% (cap) |
| 100 | +20.0 | +4.0 | +15% |

The caps matter: without them a zombie with 100 HP and 25 damage on night 50 would make the game unplayable.

Night 1 deliberately uses the same formula (+0.5 HP, +0.25 damage, +0.5% speed); this was an explicit design decision.

### 2.4 Elite mobs (every 5 nights)

- On nights divisible by 5 (5, 10, 15, …) each newly spawned hostile mob has a 15% chance to become elite.
- Elites receive:
  - armor (leather before night 15, iron from night 15, diamond from night 30),
  - a sword of the same tier (stone, iron, diamond),
  - one potion effect: Speed, Fire Resistance or Regeneration,
  - a localized nameplate prefix and a soul-fire particle/sound cue.
- No elites spawn before night 5.
- Elite nights are highlighted in chat and with a yellow boss bar.

### 2.5 Blood moons (every 10 nights)

- Every tenth night (10, 20, 30, …) is a blood moon.
- Effects:
  - extra hostile spawn attempts around every overworld player every 5 seconds (`bloodMoonSpawnMultiplier`, default 2.0) up to `bloodMoonMobCap` nearby monsters (default 40),
  - mobs spawned during the blood moon carry a tag and do not burn in sunlight (`bloodMoonMobsDontBurn`),
  - a horn and soul-fire particles play for players at sunset,
  - chat message at sunset and a warning on the night before,
  - red boss bar for the whole night.
- Lasts until dawn.
- A red sky/resource pack layer is intentionally not part of the mod.

### 2.6 Notifications

- At sunset, in each player's language: `Night 7`, `Night 10 · Elite` or `Blood Moon · Night 10`.
- The night before a blood moon: `Blood Moon tomorrow`.
- Boss bar with the current night and progress through the night.
- Command feedback and errors are localized per player.

### 2.7 Commands

| Command | Description | Permission |
|---|---|---|
| `/nightinfo` | Current night and bonuses | Everyone |
| `/nightinfo details` | Bonuses, next elite night, next blood moon, excluded count, language | Everyone |
| `/nightreset` | Reset the counter to 0 | Configurable, default level 2 |
| `/nightset <n>` | Set the night number | Configurable, default level 2 |
| `/nightadd <n>` | Add nights | Configurable, default level 2 |
| `/nightreload` | Reload the config | Configurable, default level 2 |

### 2.8 Localization

All chat announcements, boss bar text and command feedback are generated on the server from language files bundled in the mod jar. The player's Minecraft language is read from the client information packet, so the correct language is sent even when the client does not have Nightfall installed. Unknown languages and missing keys fall back to English. Elite nameplates are shared entity names and therefore use the server language (English unless `language` forces another language).

## 3. World state

Stored in the overworld's `SavedData` (serialized to NBT):

```
NightfallState {
  int night;                // survived nights (0 = no night survived yet)
  boolean bloodMoonActive;  // whether a blood moon is running
  long lastProcessedDay;    // prevents counting a day twice
  long lastAnnouncedDay;    // prevents announcing a sunset twice
  boolean sleptThisNight;   // for countOnlyWhenSleeping
  int configVersion;        // state format version for migrations
}
```

The state is per world because each world has its own history. The config only holds mod settings.

## 4. Configuration

File `config/nightfall.json` (created on first start):

```json
{
  "enabled": true,
  "countOnlyWhenSleeping": false,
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
  "bossBarEnabled": true,
  "bossBarOnlyAtNight": true,
  "soundsEnabled": true,
  "particlesEnabled": true,
  "language": "auto",
  "excludedEntities": ["minecraft:ender_dragon", "minecraft:wither"],
  "commandPermissionLevel": 2
}
```

Invalid values are clamped on load: negative coefficients become 0, probabilities stay in 0..1, intervals and caps cannot be negative, and entity ids are normalized to lowercase. New fields are written back to the file on load.

## 5. Compatibility and limitations

- Works with any hostile mob that has standard attack damage and movement speed attributes, not just zombies.
- Never touches bosses (Ender Dragon, Wither) and any entity listed in `excludedEntities`.
- Does not affect passive mobs.
- Compatible with other mods unless they overwrite mob attributes at spawn.
- Server-side: no client installation is needed for messages, boss bar, commands or mechanics.
- Blood-moon sunlight immunity uses one mixin on `Mob#isSunBurnTick` and is applied only to tagged mobs.

## 6. Out of scope

- New entities, biomes or dimensions.
- Custom models and animations.
- In-game GUI settings.
- PvP-specific multiplayer balance.
- Bedrock cross-play.
- A NeoForge build (see ROADMAP; Fabric only in 1.0.0).
