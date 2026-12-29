# Nightfall — Roadmap

## v0.1 — MVP (done)

- Night counter, HP/damage/speed curve with caps
- Chat message at sunset
- `/nightinfo`, `/nightreset`, `/nightset`
- JSON config
- CurseForge and Modrinth publication (not done; no accounts/credentials used)

## v0.2 — Events (done in 1.0.0)

- Elite mobs every 5 nights (armor, sword, effect)
- Blood moons every 10 nights (dense spawns, no burning in sunlight)
- Separate messages and warnings
- Config flags to disable events

## v0.3 — Polish (done in 1.0.0)

- Boss bar with the night number (server-side, per player, localized)
- Sounds and particles for elites and blood moons
- Expanded commands (`/nightinfo details`, `/nightadd`, `/nightreload`)
- Localization (43 languages, server-side per-player language, English fallback)

## v0.4 — Compatibility (mostly done in 1.0.0)

- NeoForge port — **not included in 1.0.0**; see note below
- Multiplayer support: world state, per-player messages, configurable command permissions
- Boss and modded entity exclusions in the config
- Tests: 37 JUnit tests and a dev-server smoke test (Fabric GameTest harness not set up)

Note on NeoForge: NeoForge builds for 26.4.1 exist only as beta versions at the time of release, and a NeoForge port needs its own entrypoints, event wiring, config and permission integration. It is a separate loader target rather than a small addition, so 1.0.0 ships Fabric only.

## v1.0 — Release (done)

- Stable state API (`NightfallApi`, `docs/API.md`)
- Player documentation (README with mechanics, commands, config, languages)
- CI build, release workflow, changelog, contributing guide, issue templates
- Version 1.0.0, tag and GitHub release with the built jar
- Updating for new Minecraft versions within 48 hours after a release (ongoing commitment)

## After 1.0

- NeoForge port
- Fabric GameTest coverage for mob spawns
- Datapack integration (entity tags for exclusions)
- Sandbox mode for testing the curve
- Port to older versions (1.21.x) if there is demand
- Partner modpack builds
