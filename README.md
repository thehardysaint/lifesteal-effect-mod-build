# Lifesteal Effect — Minecraft 1.20.1 (Forge · NeoForge · Fabric)

A lightweight, configurable multi-loader mod that adds one status effect: **Lifesteal Effect**. When a player carrying the effect deals positive damage to a living entity, the player is healed by an amount derived from the effect's amplifier and the mod's config. The effect works for melee attacks and player-owned projectiles (arrows, tridents), and every gameplay value can be tuned without rebuilding the mod. Since 1.2.1, each lifesteal heal also pops a bouncing heart + a red "+N" HP indicator in the top-right corner of the health bar — a pure HUD draw, no potion effect.

- **Game:** Minecraft Java Edition 1.20.1
- **Loaders:** Minecraft Forge 47.4.27 · NeoForge 1.20.1 (47.1.x) · Fabric (loader 0.16.14+, Fabric API 0.92.12+1.20.1)
- **Java:** 17
- **Mod ID:** `lifesteal` (kept stable so existing worlds and `/effect` commands keep working)
- **Effect ID:** `lifesteal:lifesteal`
- **License:** MIT

| You run | Download |
|---|---|
| Forge 1.20.1 (47.4.27+) | `lifesteal-<version>-forge.jar` |
| NeoForge 1.20.1 (47.1.x) | `lifesteal-<version>-neoforge.jar` |
| Fabric 1.20.1 | `lifesteal-<version>-fabric.jar` (requires **Fabric API**) |

Install exactly **one** — the three jars are alternative builds of the same mod and all declare the mod ID `lifesteal`.

---

## What it does

The effect is a *marker* effect — it has no per-tick behaviour of its own. All healing is delivered by a damage hook, which runs only after the hit has passed every vanilla check (immunity, armor, absorption) and other mods had their chance to cancel or adjust it:

| Loader | Hook |
|---|---|
| Forge / NeoForge | `LivingDamageEvent` at `EventPriority.LOWEST` |
| Fabric | mixin measuring the health lost across `LivingEntity#actuallyHurt` |

Both hooks are wired to the *same* implementation (`common/.../LifestealHealer.java`), so all three builds apply identical rules:

1. Skips cancelled events and zero/negative damage.
2. Reads the config master toggle and minimum-damage threshold.
3. Identifies the attacker as the *causing* entity of the damage source (so player-fired projectiles count).
4. Filters by source type (melee always allowed; projectiles and other indirect sources gated by config).
5. Filters by target (optionally skips players and vanilla bosses).
6. Computes the heal from amplifier + optional damage-percentage bonus.
7. Applies an optional per-hit cap and clamps to the attacker's missing health.
8. Calls `Player.heal()` on the logical server; the client receives the resulting health sync.
9. Sends a heal notification (`lifesteal:heal`) so the client can draw the HUD overlay — a bouncing heart and a "+N" HP popup in the top-right corner of the health bar. No potion effect is applied.

Because everything happens server-side, the effect behaves identically in single-player and on a dedicated server, and is not exploitable by clients.

---

## Installation

### Forge 1.20.1

1. Install **Minecraft Forge 47.x** for 1.20.1 (https://files.minecraftforge.net/).
2. Drop `lifesteal-<version>-forge.jar` into `mods/`.
3. Launch once: Forge writes `config/lifesteal-common.toml`. Edit and restart to apply.

### NeoForge 1.20.1

1. Install **NeoForge 1.20.1** (47.1.x — https://neoforged.net/).
2. Drop `lifesteal-<version>-neoforge.jar` into `mods/`.
3. Launch once: NeoForge writes the same `config/lifesteal-common.toml`.

> NeoForge 1.20.1 is a fork of Forge 47.1 that reports itself to the loader as `forge 47.1.106`. The NeoForge jar is therefore compiled against the Forge 47.1 API and asks for `forge [47.1,)`, while the plain Forge jar asks for `forge [47.4.27,)` and would be rejected by NeoForge. That is the only difference between the two jars — same classes, same behaviour.

### Fabric 1.20.1

1. Install **Fabric Loader 0.16.14+** for 1.20.1.
2. Install **Fabric API** (0.92.12+1.20.1 or newer for 1.20.1) — required: networking and HUD rendering come from it.
3. Drop `lifesteal-<version>-fabric.jar` into `mods/`.
4. Launch once: the mod writes `config/lifesteal.json` (JSON, because Fabric has no built-in config API).

Only compiled jars belong in `mods/` — source archives are ignored by the loaders.

---

## Giving the effect

The effect uses the normal vanilla command syntax. Amplifiers are zero-based, so the trailing `0` means amplifier 0 (the weakest tier), not level 1.

```mcfunction
# Infinite duration, amplifier 0
/effect give @s lifesteal:lifesteal infinite 0

# 60 seconds, amplifier 1
/effect give @s lifesteal:lifesteal 60 1

# 30 seconds, amplifier 4 (heals 4 HP per hit in FLAT mode)
/effect give @s lifesteal:lifesteal 30 4
```

To remove it:

```mcfunction
/effect clear @s lifesteal:lifesteal
```

---

## Configuration

Every option below exists in **all three builds** with the same name and default. Only the file format differs:

- **Forge / NeoForge:** `config/lifesteal-common.toml` (TOML sections, Forge-validated ranges)
- **Fabric:** `config/lifesteal.json` (the same option names grouped into objects: `healing`, `sources`, `limits`, `visual`; values are clamped on load)

Restart the game/server after editing (Fabric has no config-reload hook; Forge/NeoForge read the file at startup too).

### `[general]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `enabled` | bool | `true` | Master toggle. When `false` the effect is registered but heals nothing. |

### `[healing]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `healMode` | enum | `FLAT` | `FLAT`: amplifier 0 heals `healBaseAmount`, amplifier N heals N. `LINEAR`: `healBaseAmount + amplifier × healPerAmplifier`. |
| `healBaseAmount` | double | `0.5` | Base heal in HP (1 HP = half a heart). |
| `healPerAmplifier` | double | `1.0` | `LINEAR` mode only: extra HP per amplifier level. |
| `healPercentageOfDamage` | double | `0.0` | Bonus heal as a fraction of damage dealt. `0.25` = +25%. Range `0.0`–`10.0`, so values above `1.0` (e.g. `1.5` = 150% of damage dealt) are valid. |
| `maxHealPerHit` | double | `0.0` | Hard cap per hit in HP. `0.0` = uncapped. |
| `amplifierCap` | int | `255` | Clamps the effect amplifier (vanilla stores 0–255). |
| `minDamageToTrigger` | double | `0.0` | Damage below this (in HP) does not trigger lifesteal. |

### `[sources]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `allowProjectile` | bool | `true` | If `false`, only melee triggers lifesteal — arrows, tridents, thrown items and fireballs are ignored. |
| `allowIndirect` | bool | `true` | If `false`, non-projectile indirect damage (thorns, TNT, …) is ignored. |
| `blacklistBosses` | bool | `false` | If `true`, damaging the Ender Dragon, Wither, Elder Guardian or Warden does not lifesteal. |
| `blacklistPlayers` | bool | `false` | If `true`, damaging other players does not lifesteal (PvP off for lifesteal). |

### `[limits]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `respectMaxHealth` | bool | `true` | If `true`, the final heal is clamped to the attacker's missing health (no overheal). Leave `true` unless you run a mod that allows overhealing. |

### `[visual]` — HUD overlay (1.2.1+)

No potion effect is ever applied, so no "Regeneration" icon shows up in your inventory. When a lifesteal heal happens the server sends a small notification and the overlay draws a bouncing heart + a "+N" HP popup in the top-right corner of your health bar. The overlay is identical on all three loaders (it is the same class).

| Key | Type | Default | Description |
|---|---|---:|---|
| `overlayEnabled` | bool | `true` | Master toggle. When `false`, nothing is drawn (and the server sends no notifications). |
| `popupColor` | int (RGB) | `0xFF0000` | Color of the "+N" popup text. Red by default; `0x00FF00` green, `0xFFFF00` yellow, `0xFFFFFF` white. In the Fabric JSON file write the decimal value (e.g. `16711680`). |
| `popupDurationTicks` | int (10–200) | `40` | How long the popup stays visible (20 ticks = 1 s). |
| `popupRisePixels` | double (0–64) | `16.0` | How many pixels the popup rises (and fades) over its lifetime. |
| `heartBounceEnabled` | bool | `true` | Draws a small bobbing heart above the health bar on each heal. |
| `heartBounceDurationTicks` | int (2–60) | `10` | How long the heart-bounce lasts. |
| `popupShowDecimal` | bool | `false` | `true` shows the exact heal (`+0.5`); `false` rounds to whole HP (`+1`) and falls back to one decimal when the heal is too small to round up (a 0.5 HP heal shows `+0.5`, never `+0`). |
| `onlySelf` | bool | `true` | `true`: only the player who landed the hit sees the popup. `false`: players within 32 blocks in the same dimension also see it. |

The overlay also stays out of the way: it is hidden while any screen is open (inventory, chat, pause menu) and is clamped inside the window at any GUI scale.

### Example: a balanced RPG-style lifesteal

```toml
# Forge / NeoForge — config/lifesteal-common.toml
[general]
enabled = true

[healing]
healMode = "LINEAR"
healBaseAmount = 0.5
healPerAmplifier = 0.5
healPercentageOfDamage = 0.15
maxHealPerHit = 6.0
amplifierCap = 10
minDamageToTrigger = 1.0

[sources]
allowProjectile = true
allowIndirect = false
blacklistBosses = true
blacklistPlayers = true

[limits]
respectMaxHealth = true

[visual]
overlayEnabled = true
popupColor = 0xFF0000
popupDurationTicks = 40
popupRisePixels = 16.0
heartBounceEnabled = true
heartBounceDurationTicks = 10
popupShowDecimal = false
onlySelf = true
```

```json
// Fabric — config/lifesteal.json (same values, JSON shape)
{
  "enabled": true,
  "healing": {
    "healMode": "LINEAR",
    "healBaseAmount": 0.5,
    "healPerAmplifier": 0.5,
    "healPercentageOfDamage": 0.15,
    "maxHealPerHit": 6.0,
    "amplifierCap": 10,
    "minDamageToTrigger": 1.0
  },
  "sources": {
    "allowProjectile": true,
    "allowIndirect": false,
    "blacklistBosses": true,
    "blacklistPlayers": true
  },
  "limits": { "respectMaxHealth": true },
  "visual": {
    "overlayEnabled": true,
    "popupColor": 16711680,
    "popupDurationTicks": 40,
    "popupRisePixels": 16.0,
    "heartBounceEnabled": true,
    "heartBounceDurationTicks": 10,
    "popupShowDecimal": false,
    "onlySelf": true
  }
}
```

With this config: amplifier 0 heals `0.5 + 15% of damage`; amplifier 5 heals `0.5 + 5×0.5 + 15% of damage`; no hit heals more than 6 HP; bosses and other players are immune; and the heal never overheals.

---

## Build

### Prerequisites

- **JDK 17** (a full JDK, not just a JRE). Temurin 17 is recommended.
- Internet access for the first build of each loader (Gradle downloads the loader + Minecraft dev artifacts).

### Building

Each loader is an **independent Gradle build** in its own directory. They share `common/` (gameplay + HUD) and the version numbers in the root `gradle.properties`.

```bash
# Linux / macOS
./gradlew -p forge    build     # -> forge/build/libs/lifesteal-<version>.jar
./gradlew -p neoforge build     # -> neoforge/build/libs/lifesteal-<version>.jar
./gradlew -p fabric   build     # -> fabric/build/libs/lifesteal-<version>.jar

# Or build and verify all three at once:
./build.sh

# Windows: build.bat builds all three in order
```

The included `gradlew` bootstraps Gradle 8.8 into `~/.gradle/manual` on first run; no separate Gradle install is needed. `gradle/wrapper/gradle-wrapper.properties` pins the same version for IDEs that prefer the standard wrapper layout.

### Releasing

1. Bump `mod_version` in `gradle.properties` (one number drives all three jars).
2. Add a matching `## Lifesteal Effect <version> — <title>` section to `CHANGELOG.md` (the release body is extracted from it).
3. Push the tag:

```bash
git tag -a v1.2.4 -m "Lifesteal Effect 1.2.4" && git push origin v1.2.4
```

`release.yml` builds all three loaders in parallel, verifies each jar's contents, packages a source archive, and creates the GitHub Release with `lifesteal-<version>-forge.jar`, `-neoforge.jar`, `-fabric.jar` and the source zip. It can also be started manually from the Actions tab with an explicit version (it must match `mod_version`).

### Continuous integration

- **`build.yml`** — on every push and pull request (and manually). A matrix job builds **forge**, **fabric** and **neoforge** separately, so one broken loader never hides the others, and uploads each jar as an artifact.
- **`scripts/verify-jar.sh`** — run by both workflows on every built jar. It fails the build unless the jar contains the shared classes (`LifestealHealer`, `LifestealHud`, `HealPopups`, the effect, the lang file, the icon), the loader-specific entry points, metadata that declares the right version and dependency range, and — for Fabric — a mixin refmap that actually maps `actuallyHurt`.

---

## Compatibility notes

- **`mod_id` is intentionally kept as `lifesteal`** on all loaders. Renaming it would break existing `/effect` commands and world save data that references `lifesteal:lifesteal`. Only the display name differs per jar.
- **Install one jar only.** The three builds are alternatives, not add-ons.
- **Forge / NeoForge 1.20.1** share the `net.minecraftforge` API; that is why the NeoForge jar is compiled against Forge 47.1 and only the metadata (version range) differs. NeoForge 1.20.1 registers itself as `forge 47.1.106`, so a Forge jar requiring 47.4.27+ cannot load there — use the NeoForge jar.
- **Fabric** has no Forge-style config API and no "after damage" event on 1.20.1, so the mod ships its own JSON config and a small mixin (`lifesteal.mixins.json`). In 1.20.1 armor, enchantment and absorption mitigation all happen *inside* `LivingEntity#actuallyHurt`, so the mixin captures health at the method head and compares it at return — the same post-mitigation point at which Forge fires `LivingDamageEvent`. One deviation: on a **lethal** hit the target's health floors at zero, so the measured damage is clamped to its remaining health. With the default `FLAT` mode this changes nothing; it only matters if `healPercentageOfDamage` is enabled and the hit overkills.
- **Healing** goes through `Player.heal()`, which respects the vanilla max-health attribute. Mods that raise max health (e.g. Apotheosis, Tough As Nails) are supported automatically on every loader.
- **No third-party APIs** are required on Forge/NeoForge. Fabric requires **Fabric API** (networking + HUD rendering).

---

## Project layout

```text
LifestealEffect/
├─ common/                          # loader-independent code — no loader imports
│  ├─ src/main/java/com/hardysaint/lifesteal/
│  │  ├─ LifestealHealer.java        # all gameplay rules (damage -> heal)
│  │  ├─ LifestealSettings.java      # immutable config snapshot (records)
│  │  ├─ effect/LifestealEffect.java # marker MobEffect (category + tint)
│  │  └─ client/
│  │     ├─ LifestealHud.java        # HUD render: heart bounce + "+N" popup
│  │     └─ HealPopups.java          # popup queue + "+N" formatting
│  └─ src/main/resources/            # assets shared by all three jars
│     ├─ assets/lifesteal/lang/en_us.json
│     ├─ assets/lifesteal/textures/mob_effect/lifesteal.png
│     ├─ icon.png
│     └─ pack.mcmeta
├─ forge/                            # ForgeGradle build (Forge 47.4.27)
│  ├─ build.gradle · settings.gradle
│  └─ src/main/
│     ├─ java/com/hardysaint/lifesteal/
│     │  ├─ LifestealMod.java        # @Mod entry: effect + config + network
│     │  ├─ config/LifestealConfig.java   # ForgeConfigSpec -> LifestealSettings
│     │  ├─ effect/ModEffects.java   # DeferredRegister for the effect
│     │  ├─ event/LifestealEvents.java    # LivingDamageEvent (LOWEST)
│     │  ├─ network/ModMessages.java      # SimpleChannel + broadcast radius
│     │  ├─ network/LifestealHealPacket.java · ClientProxy.java
│     │  └─ client/LifestealOverlay.java  # registerAboveAll -> LifestealHud
│     └─ resources/META-INF/mods.toml
├─ neoforge/                         # same sources, Forge 47.1 API, [47.1,) range
│  ├─ build.gradle · settings.gradle
│  └─ src/main/resources/META-INF/mods.toml
├─ fabric/                           # Loom build (Mojang mappings)
│  ├─ build.gradle · settings.gradle
│  └─ src/main/
│     ├─ java/com/hardysaint/lifesteal/fabric/
│     │  ├─ LifestealFabric.java      # ModInitializer: effect + config
│     │  ├─ LifestealFabricClient.java# payload receiver + HudRenderCallback
│     │  ├─ FabricConfig.java         # config/lifesteal.json (Gson)
│     │  ├─ FabricNetwork.java        # lifesteal:heal custom payload
│     │  ├─ FabricHooks.java          # shared healer + notification
│     │  └─ mixin/LivingEntityMixin.java
│     └─ resources/fabric.mod.json · lifesteal.mixins.json
├─ scripts/verify-jar.sh             # CI jar-content verification
├─ gradle.properties                 # ONE version + all loader versions
├─ build.sh                          # builds + verifies all three jars
├─ build.bat                         # same, for Windows
├─ gradlew / gradlew.bat             # Gradle 8.8 bootstrapper
└─ .github/workflows/                 # build.yml (matrix) · release.yml (3 jars)
```

---

## Test checklist

Run the same list on every loader you ship (Forge, NeoForge, Fabric). Steps 1–10 apply to all three; the config file name differs as noted.

1. Start the game with the loader + matching jar installed.
2. Run `/effect give @s lifesteal:lifesteal infinite 0`.
3. Take some damage, then hit a living mob once. Confirm health rises by `0.5 HP` (¼ heart) — the default `healBaseAmount`.
4. Repeat with amplifier 1 and confirm `1 HP` is restored (default `FLAT` mode).
5. Repeat with amplifier 2 and confirm `2 HP` is restored.
6. Fire a player-owned arrow at a mob to verify projectile support.
7. Set `allowProjectile = false` (`config/lifesteal-common.toml` on Forge/NeoForge, `config/lifesteal.json` on Fabric), restart, and confirm arrows no longer lifesteal.
8. Set `blacklistPlayers = true`, restart, hit another player, and confirm no heal.
9. Set `healPercentageOfDamage = 0.5`, restart, deal a large hit, and confirm the heal scales with damage. Set it to `1.5` and confirm the mod still loads and heals for 150% of the damage dealt.
10. Repeat steps 2–4 on a dedicated server to verify server-side synchronisation.
11. With default config, hit a mob while on partial health and confirm a bouncing heart + red "+N" popup appears next to the health bar, and **no** Regeneration icon appears in the inventory.
12. Set `popupColor` to green (`0x00FF00`, or `65280` in the Fabric JSON), restart, hit a mob, and confirm the popup is green.
13. Set `overlayEnabled = false`, restart, hit a mob, and confirm no popup/heart appears (the heal still works).
14. Set `onlySelf = false`, stand within 32 blocks of a second player, and confirm both screens show the popup. Move more than 32 blocks away and confirm the other player stops seeing it.
15. Throw a snowball at a mob with `allowProjectile = true` and confirm it lifesteals; set `allowProjectile = false` and confirm it no longer does.
16. Hit a mob, then immediately open your inventory (or Esc) while the popup is still fading — the popup must not draw over the GUI.
17. With `respectMaxHealth = false` and `popupShowDecimal = false`, take damage to 18/20 HP and land a hit that would heal more than 2 HP: the popup shows the HP actually gained, not the full computed heal.
18. With the default 0.5 HP heal, confirm the popup reads "+0.5" rather than "+0".
19. Set `blacklistBosses = true`, hit a Warden, and confirm no heal/popup fires.
20. (1.2.4, Fabric) Confirm the jar loads with Fabric API installed and that removing Fabric API makes the loader report the missing dependency instead of crashing mid-game.
21. (1.2.4, NeoForge) Confirm `lifesteal-<version>-neoforge.jar` loads on NeoForge 1.20.1, and that `lifesteal-<version>-forge.jar` is rejected there with a Forge-version error (expected — use the right jar).

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md). Highlights:

- **1.2.4** — Multi-loader release: one shared implementation compiled into **three jars** (Forge 1.20.1, NeoForge 1.20.1, Fabric 1.20.1). Fabric gets a mixin damage hook, a Fabric API HUD callback, a `lifesteal:heal` payload and a JSON config with the same option names; the NeoForge jar targets the Forge 47.1 API so NeoForge 1.20.1's `forge 47.1.106` satisfies its dependency range. CI and release now build and verify all three.
- **1.2.3** — HUD and config fixes: the popup no longer draws on top of open screens; it reports the HP actually restored instead of the requested heal, and small heals show "+0.5" instead of "+0"; popups stay inside the window at any GUI scale; `healPercentageOfDamage` accepts values above `1.0`; the Warden counts as a boss for `blacklistBosses`; the release workflow matches the exact changelog heading.
- **1.2.2** — Correctness and performance pass: the `onlySelf` option now actually works (nearby players see the popup when it is `false`); thrown items and fireballs are classified as projectiles; self-inflicted damage never lifesteals; the HUD overlay does one allocation-free pass per frame and no longer cuts the heart bounce short when its duration exceeds the popup's.
- **1.2.1** — Hotfix: removed the Regeneration/Absorption potion effects from 1.2.0 (no more "Regeneration" icon in your inventory). Replaced with a pure HUD overlay — a bouncing heart + a red "+N" HP popup in the top-right corner of the health bar, driven by a server→client notification. Fully config-driven (color, duration, rise, decimal vs rounded, only-self).
- **1.2.0** — Added golden-apple-style heart-bounce visual on every lifesteal heal (brief Regeneration effect, configurable duration/amplifier/particles), plus an optional Absorption effect for gold hearts. Both are config-driven and add no extra healing by default. *(Superseded by 1.2.1.)*
- **1.1.0** — Renamed display name to "Lifesteal Effect"; added a full Forge config (heal mode, base, per-amplifier, damage-percentage, caps, source/target filters); added GitHub Actions CI and release workflows; replaced the effect icon with the provided PNG (18×18) and added a 128×128 mod logo; rewrote documentation.
- **1.0.0** — Initial release. Single hardcoded lifesteal effect (amplifier 0 → 0.5 HP, amplifier N → N HP).

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). PRs that add config options, translations, or compatibility hooks are welcome — gameplay changes belong in `common/` so every loader gets them. Bug reports should include the loader and version (Forge / NeoForge / Fabric), the relevant slice of the config file, and (if possible) a `latest.log` excerpt.

---

## License

MIT — see [LICENSE](LICENSE). Copyright © 2026 hardysaint.
