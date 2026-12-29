# Contributing to Nightfall

Thanks for considering a contribution. Bug reports, language improvements and code changes are welcome.

## Reporting bugs

Use the bug report issue template and include:

- Nightfall version and Minecraft version
- Fabric Loader and Fabric API versions
- Whether the issue happens in singleplayer or on a dedicated server
- Steps to reproduce and what you expected to happen
- Relevant lines from `logs/latest.log` (remove any private server details)

## Suggesting features

Open an issue with the feature request template. Keep the design philosophy in mind: Nightfall should stay readable, server-side and configurable, with no hidden mechanics.

## Development setup

Requirements: JDK 25.

```bash
./gradlew test
./gradlew build
./gradlew runServer
```

- Source code lives in `src/main/java/dev/fall1ar/nightfall`.
- Language files live in `src/main/resources/assets/nightfall/lang`. Every file must contain all keys from `en_us.json` and keep the same format placeholders (`%d`, `%.1f`, `%s`); a unit test enforces this.
- Pure logic (curve formulas, schedules, config validation) belongs in classes without Minecraft dependencies so it can be unit tested.

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Keep changes focused and add or update tests when behavior changes.
3. Run `./gradlew build` and make sure all tests pass.
4. Write commit messages and code comments in English.
5. Describe what changed and why in the pull request.

By contributing, you agree that your contributions are licensed under the MIT License.
