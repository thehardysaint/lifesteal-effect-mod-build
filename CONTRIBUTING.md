# Contributing to Lifesteal Effect

Thanks for your interest in improving the mod. This is a small, single-purpose mod that now ships for three loaders (Forge, NeoForge and Fabric) from one shared implementation, so the contribution flow is intentionally light — but changes must keep the three builds in step.

## Ways to contribute

- **Bug reports** — include the Minecraft version, the loader and its build (e.g. Forge `47.4.27`, NeoForge `47.1.106`, Fabric loader `0.16.14` + Fabric API version), the relevant slice of the config file (`config/lifesteal-common.toml` on Forge/NeoForge, `config/lifesteal.json5` on Fabric), and a `latest.log` excerpt from around the issue. A minimal repro command (`/effect give @s lifesteal:lifesteal ...`) helps a lot.
- **Config feature requests** — new tunable options are very welcome. Open an issue first describing the option and its default so we can agree on the design before you write code.
- **Translations** — add a new `assets/lifesteal/lang/<locale>.json` file with the `effect.lifesteal.lifesteal` key. Keep the value short enough to fit the inventory effect panel.
- **Compatibility hooks** — if your mod adds a damage source type or a custom boss, a small PR that teaches `LifestealHealer` about it is appreciated (it lives in `common/`, so all three loaders get it). Prefer config-driven behaviour over hardcoding other mods' classes.
- **Code quality / refactors** — keep the diff focused; one concern per PR.

## Repository layout

- `common/` — loader-independent gameplay (`LifestealHealer`), the config snapshot (`LifestealSettings`), the HUD renderer (`LifestealHud`), the popup queue (`HealPopups`), the effect class and the shared assets. **This directory must not import any loader classes**; it is compiled into all three jars.
- `forge/` — ForgeGradle build, Forge-specific entry point, `ForgeConfigSpec`, `SimpleChannel`, HUD registration.
- `neoforge/` — second ForgeGradle build that reuses `forge/`'s Java sources but compiles against the Forge 47.1 API (what NeoForge 1.20.1 implements) and declares a `[47.1,)` dependency range.
- `fabric/` — Loom build with Mojang mappings: `fabric.mod.json`, a damage mixin, `HudRenderCallback`, a custom payload and a JSON5 config.
- `command/` (inside `common/`) — the loader-independent `/lifesteal status|reload` command; each loader supplies a small `Access` implementation (`ForgeCommands`, `FabricCommands`).
- `scripts/verify-jar.sh` — the CI gate that checks every built jar's contents and metadata.
- `changelogs/v<version>.md` — the combined per-release changelog; it *is* the GitHub release body.
- `sources/lifesteal-effect-<version>-source.zip` — the archived source for each release.

## Release checklist (maintainers)

1. `mod_version` in `gradle.properties` = the version being released (the release workflow refuses to publish otherwise).
2. Write `changelogs/v<version>.md`: it must start with the yellow fun line, then
   `# Lifesteal Effect vX.Y.Z — <title>`, an intro paragraph, `## What's New`, `## Features`,
   `## Requirements`, `## How to Install`, `## How to Use`, `## Technical Notes`, `## Feedback`.
3. Add the matching summary section at the top of `CHANGELOG.md`.
4. `./scripts/package-source.sh <version>` and commit the zip in `sources/`.
5. Push a PR, let `build.yml` go green, then tag: `git tag -a v<version> -m "Lifesteal Effect <version>" && git push origin v<version>`.
6. Check the release: three jars + one source zip, body ending in a link to `changelogs/v<version>.md`.

## Development setup

1. Install **JDK 17** (Temurin 17 recommended).
2. Clone the repo and run each build once to download the loader/Minecraft dev artifacts:
   ```bash
   ./gradlew -p forge build && ./gradlew -p neoforge build && ./gradlew -p fabric build
   ```
3. Import a loader directory (`forge/`, `neoforge/` or `fabric/`) into IntelliJ IDEA or Eclipse as a Gradle project, and use its generated run configurations (`runClient` / `runServer`) to launch a dev environment.
4. Config files appear at `<loader>/run/config/lifesteal-common.toml` (Forge/NeoForge) or `<loader>/run/config/lifesteal.json5` (Fabric) after the first launch.

## Coding conventions

- Java 17 language level. Use `instanceof` pattern matching where it reads cleanly (the codebase already does).
- One class per file; `final` on classes that aren't designed for subclassing.
- Keep the effect as a *marker* — all gameplay logic lives in `common/.../LifestealHealer`. Don't add per-tick behaviour to `LifestealEffect` unless it cannot be expressed as a damage reaction.
- Every new tunable value must be added to **both** config implementations with the same name and default: `forge/src/main/java/.../config/LifestealConfig.java` (also used by the NeoForge build) and `fabric/src/main/java/.../FabricConfig.java`. Both must produce it through `LifestealSettings`, so `common/` stays loader-free. Add a row to the README config table and an entry in `CHANGELOG.md`.
- Never reference a loader class from `common/`; CI builds all three loaders, so a stray import breaks every jar at once.
- Prefer `DamageSource.is(DamageTypes.X)` checks over stringly-typed source name comparisons.
- Don't introduce third-party dependencies. If a feature truly needs one, discuss in an issue first.

## Submitting a PR

1. Branch off `main`: `feat/<short-description>` or `fix/<short-description>`.
2. Keep the PR to one concern. Split unrelated changes into separate PRs.
3. Build all three loaders locally and confirm they succeed: `./gradlew -p forge build && ./gradlew -p neoforge build && ./gradlew -p fabric build` (or run `scripts/verify-jar.sh` on each jar, which is what CI does).
4. Update `CHANGELOG.md` under an `[Unreleased]` heading (or the next version if you know it); maintainers mirror the release text into `changelogs/v<version>.md`.
5. If you add a config option, update the README config table and the test checklist.
6. Describe the change, the reasoning, and how you tested it. Screenshots/logs help.

## Code of conduct

Be kind and specific. Disagree about code, not people.

## License

By contributing, you agree your contributions are licensed under the project's MIT license (see [LICENSE](LICENSE)).
