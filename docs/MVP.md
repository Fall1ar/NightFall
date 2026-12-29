# Nightfall — MVP (v0.1) status

Goal: a mod that can be published and shown without embarrassment. This page records what the original MVP included and its current status; all items were completed by v1.0.0.

## Included

1. **Night counter** — `NightfallState`, saved per world, survives restarts and player death.
2. **Difficulty curve** — HP, damage and speed with caps, applied to new hostile mobs at spawn.
3. **Chat message at sunset** — localized short night message.
4. **Commands** — `/nightinfo`, `/nightreset`, `/nightset <n>` (plus `/nightadd`, `/nightreload` in 1.0).
5. **Config** — `config/nightfall.json` with coefficients and switches.
6. **Publication** — CurseForge and Modrinth pages were planned but have not been created; the repository and GitHub release are ready.

## Deliberately left out of v0.1 (later delivered)

- Blood moons — delivered in v0.2.
- Elite mobs with armor and weapons — delivered in v0.2.
- Boss bar and visual effects — delivered in v0.3.
- NeoForge port — not delivered in 1.0 (see ROADMAP).
- In-game GUI settings — not planned.

## Completion checklist

- [x] New world: night 1 uses the documented formula (+0.5 HP, +0.25 damage, +0.5% speed). The formula was kept by explicit owner decision.
- [x] `/nightset 30` → mobs receive capped damage (+4) and speed (+15%); health is +15 of +20 and reaches the cap on night 40.
- [x] Restarting the world preserves the counter.
- [x] Player death does not reset the counter (`SavedData` per world).
- [x] Passive mobs and bosses are unaffected.
- [x] `./gradlew build` succeeds on JDK 25.
- [x] The jar loads in Fabric 26.4.1 without errors (dev server smoke test).
- [ ] CurseForge and Modrinth pages published.
