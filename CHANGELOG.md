# Changelog

From 1.2.5 on, every release keeps a full changelog document in
[`changelogs/`](changelogs/) — the file is the source of the GitHub release body and the text
pasted into CurseForge and Modrinth. This file stays the quick, linear history.

## Lifesteal Effect 1.2.5 — Commands & Commented Configs

Added a `/lifesteal` command to every build. `/lifesteal status` prints all 21 live settings, the config file path and the sender's own Lifesteal level and remaining duration, and is available to anyone. `/lifesteal reload` re-reads the config at permission level 2: on Fabric it really re-parses `config/lifesteal.json5`; on Forge and NeoForge the config watcher has already applied the edit, so the command confirms the live values instead of pretending to re-read them. Both commands share one implementation in `common/`, so the output is identical on the three loaders.

Moved the Fabric config to JSON5 at `config/lifesteal.json5`. `//` and `/* */` comments and trailing commas are accepted (the reader strips them before handing the text to Gson, so no JSON5 library is bundled), and the generated default file now carries a short header explaining itself. A `config/lifesteal.json` written by 1.2.4 or older is still read and is migrated on first launch; the old file is left in place so a downgrade keeps working. A file that fails to parse keeps the previous settings in use, logs the error and stays on disk to be fixed.

Cached the Fabric settings snapshot instead of rebuilding it from Gson on every damage event and every HUD frame; the snapshot is rebuilt when the file is loaded, written or reloaded.

Hardened `scripts/verify-jar.sh`: it now fails a jar that is missing `LifestealCommand` (and its nested `Access`/`ReloadResult` types), the loader's command registration class, or the `lifesteal.command.*` translation strings — so a release cannot ship a command that prints raw keys.

Changed the release process. Each release now keeps `changelogs/v<version>.md` (the combined Forge/NeoForge/Fabric changelog, opening with the yellow fun line) and `sources/lifesteal-effect-<version>-source.zip` in the repository; the GitHub release body is rendered from the changelog file and ends with a link to it, and the release assets are the three loader jars plus that source zip. `scripts/release-notes.sh` and `scripts/package-source.sh` do the work, and `release.yml` refuses to publish when the changelog file is missing or `mod_version` does not match the tag.

Released for Minecraft 1.20.1 (Forge 47.4.27, NeoForge 47.1.x, Fabric 1.20.1). Full changelog: [`changelogs/v1.2.5.md`](changelogs/v1.2.5.md).

## Lifesteal Effect 1.2.4 — One Mod, Three Loaders

Lifesteal Effect now ships as three jars built from a single implementation: Minecraft Forge 1.20.1, NeoForge 1.20.1 and Fabric 1.20.1. Gameplay, filtering and the HUD overlay are byte-for-byte the same on all three.

Restructured the project into a shared `common/` module plus one Gradle build per loader (`forge/`, `neoforge/`, `fabric/`). The healing rules (`LifestealHealer`), the config snapshot (`LifestealSettings`), the HUD renderer (`LifestealHud`), the popup queue (`HealPopups`) and the effect class are no longer duplicated per loader; each build compiles them together with its own thin glue.

Added the Fabric build: a mixin around `LivingEntity#actuallyHurt` as the damage hook (Fabric API 1.20.1 has no "after damage" event), Fabric's `HudRenderCallback` for the overlay, a `lifesteal:heal` custom payload for the heal notification, and a JSON config at `config/lifesteal.json` with the same option names, defaults and clamping as the TOML. Requires Fabric API. Because 1.20.1 applies armor/absorption mitigation *inside* `actuallyHurt`, the mixin measures the health actually lost across the method — the same post-mitigation point at which Forge fires `LivingDamageEvent`. On a lethal hit that figure is clamped to the target's remaining health, which is invisible in the default `FLAT` mode and only affects `healPercentageOfDamage` on overkill.

Added the NeoForge 1.20.1 build: NeoForge 47.1.x is a fork of Forge 47.1 that reports itself to the loader as `forge 47.1.106`, so its jar is compiled against the Forge 47.1 API and asks for `forge [47.1,)`. The plain Forge jar asks for `[47.4.27,)` and is therefore rejected by NeoForge — that asymmetry is the reason a second Forge-API jar exists at all, and the two jars contain the same classes.

Build system: each loader is an independent Gradle build driven by one `mod_version` in the root `gradle.properties`; `build.bat` builds all three. CI builds the three loaders as separate matrix jobs so one broken loader cannot hide another, and `scripts/verify-jar.sh` now fails a build unless every jar contains the shared classes, the loader entry points, correct metadata (version and dependency range) and, for Fabric, a mixin refmap that actually maps `actuallyHurt`.

Release workflow: builds every loader, refuses to publish unless all three jars exist and pass verification, and attaches `lifesteal-<version>-forge.jar`, `lifesteal-<version>-neoforge.jar`, `lifesteal-<version>-fabric.jar` and the source archive to the GitHub Release.

Removed the checked-in `artifacts/` binaries (1.2.2); release assets are the distribution channel now that there are three jars per version.

Documented the per-loader install steps, the Fabric JSON config and its differences from the TOML, and extended the manual test checklist with NeoForge/Fabric specific checks.

Released for Minecraft 1.20.1 (Forge 47.4.27, NeoForge 47.1.x, Fabric 1.20.1).

## Lifesteal Effect 1.2.3 — HUD & Config Fixes

Kept the HUD popup off open screens: the overlay layer is drawn behind the inventory, chat, pause menu and death screen too, so a heal popup could float on top of a GUI. The overlay now skips rendering while any screen is open (the heal itself is unchanged, and queued popups simply expire).

Made the "+N" popup report the HP actually restored instead of the requested heal. `Player.heal()` always clamps to max health, so with `respectMaxHealth = false` a 6 HP hit used to show a "+6" even when only 2 HP could be gained.

Stopped tiny heals from printing "+0": with `popupShowDecimal = false`, the default 0.5 HP heal rounded to zero and looked broken. A heal that rounds to 0 now falls back to one decimal ("+0.5").

Clamped the popup and heart to the window edge, so a narrow window or a high GUI scale no longer clips the "+N" text off the right side of the screen.

Clamped event ages to zero, so a backwards system-clock jump can no longer freeze popups on screen indefinitely.

Raised the `healPercentageOfDamage` range from 1.0 to 10.0. Values above 1.0 (e.g. 1.5 = 150% of damage dealt) used to be silently rejected/clamped by the config spec, which made high-lifesteal builds impossible to configure.

Added the Warden to `blacklistBosses`, alongside the Ender Dragon, Wither and Elder Guardian.

Clamped non-finite heal values from extreme config entries (e.g. an absurd `healBaseAmount`), which used to widen to infinity and print "+Infinity" in the popup.

Documented that `overlayEnabled` acts as both a server-side master switch for the packets and a per-client switch for drawing, and clarified which config sections are read client-side.

Release workflow: the changelog section is now matched on the exact version heading, so releasing 1.2.3 can never pick up a future 1.2.30 section.

Released for Minecraft 1.20.1 Forge.

## Lifesteal Effect 1.2.2 — Correctness & Performance Pass

Fixed the `onlySelf` option, which was defined and documented in 1.2.1 but never read by any code. It now works: `true` (default) sends the HUD notification to the attacker only, `false` also sends it to players within 32 blocks in the same dimension.

Classified thrown items (snowballs, eggs) and fireballs as projectiles, so `allowProjectile` now gates them as documented instead of silently lumping them in with thorns/TNT.

Ignored self-inflicted damage, so a modded source that damages the attacker can never lifesteal.

Fixed the heart bounce being cut short when `heartBounceDurationTicks` is longer than `popupDurationTicks`: events are now kept until their longest animation finishes.

Optimised the HUD overlay to a single allocation-free pass per frame — the "+N" label is formatted once when the packet arrives instead of every frame, expired events are evicted in the same loop, and the second scan for the newest event is gone.

Corrected the `allowProjectile` / `allowIndirect` config comments, the `onlySelf` documentation, and the install instructions (source archives don't belong in `mods/`).

Released for Minecraft 1.20.1 Forge.

## Lifesteal Effect 1.2.1 — Pure HUD Indicator Hotfix

Removed the Regeneration and Absorption potion effects introduced in 1.2.0. Lifesteal no longer applies any status effect, so no "Regeneration" icon appears in the player's inventory.

Added a custom HUD overlay that fires on every lifesteal heal — purely a screen draw, no potion effect.

Added a bouncing heart indicator in the top-right corner of the health bar, the same wobble feel natural hunger-regen produces.

Added a "+N" HP popup in the top-right corner of the health bar showing how much was lifestealed, red by default.

Added popup color configuration as an RGB int (default 0xFF0000 red; supports green, yellow, orange, white, etc.).

Added popup duration config (ticks), popup rise/fade pixels, and a toggle to show the heal as a decimal (+0.5) vs rounded (+1).

Added a toggle for the heart-bounce animation and its duration.

Added a "show only my own lifesteal" toggle (default true).

Added a server-to-client network channel and LifestealHealPacket so the client knows when a lifesteal heal happened without any potion effect.

Made the network handler dist-safe so dedicated servers never load client-only classes.

Released for Minecraft 1.20.1 Forge.

## Lifesteal Effect 1.2.0 — Heart-Bounce Visual Update

Added golden-apple-style heart-bounce animation on every lifesteal heal.

Added a brief vanilla Regeneration effect (40 ticks / 2s by default) to the attacker when lifesteal heals them.

Added config option to enable/disable the visual regen.

Added config option for regen duration in ticks (1-1200, default 40).

Added config option for regen amplifier (0-255, default 0).

Added config option to toggle regen sparkle particles on/off.

Added optional Absorption effect (gold hearts) for a golden-apple feel.

Added config option to enable/disable absorption (off by default).

Added config option for absorption amount in HP (1-16, default 4).

Kept the visual purely cosmetic by default — no extra healing added unless duration is raised past 50 ticks or absorption is enabled.

Ensured existing stronger/longer regen (real golden apples, beacons) is not overwritten by the short visual blip.

Released for Minecraft 1.20.1 Forge.

## Lifesteal 1.1.0 — Config & Polish Update

Renamed mod display name from "Lifesteal" to "Lifesteal Effect".

Added Forge config file support (`config/lifesteal-common.toml`).

Added configurable heal modes: FLAT and LINEAR.

Added base heal amount and per-amplifier scaling options.

Added heal-as-percentage-of-damage-dealt option for RPG-style lifesteal.

Added maximum heal per hit cap to prevent overhealing.

Added minimum damage threshold to trigger healing.

Added toggle for projectile damage sources (arrows, tridents).

Added toggle for indirect damage sources (thorns, TNT, etc.).

Added blacklist for boss entities (Ender Dragon, Wither, Elder Guardian).

Added blacklist for player targets (PvP control).

Added max-health clamping protection so healing never exceeds the entity's maximum health.

Added global enable/disable toggle for the entire mod.

Added amplifier cap (0-255) to bound the heal amount.

Added updated mod icon and 128x128 mod logo.

Updated `mods.toml` and `pack.mcmeta` metadata for the new name and version.

Updated `build.gradle` with corrected Forge and Java toolchain versions.

Added standard Gradle 8.8 wrapper and Foojay toolchain resolver for self-bootstrapping builds.

Added GitHub Actions CI for automated builds and releases.

Rewrote README with install instructions, config reference, and command examples.

Added LICENSE, CONTRIBUTING, and supporting documentation files.

Maintained full backward compatibility with existing effect registration (`lifesteal:lifesteal`).

Released for Minecraft 1.20.1 Forge.

## Lifesteal 1.0.0 — Initial Release

Added the new Lifesteal status effect.

Added amplifier support from 0 to 255.

Added amplifier-based health restoration.

Added support for damaging players and other living entities.

Added custom Lifesteal effect icon.

Implemented server-side healing.

Initial release for Minecraft 1.20.1 Forge.
