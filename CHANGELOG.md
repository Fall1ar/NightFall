# Changelog

All notable changes to Nightfall are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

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
