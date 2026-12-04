# Lifesteal Effect — Minecraft Forge 1.20.1

A lightweight, configurable Forge mod that adds one status effect: **Lifesteal Effect**. When a player carrying the effect deals positive damage to a living entity, the player is healed by an amount derived from the effect's amplifier and the mod's config. The effect works for melee attacks and player-owned projectiles (arrows, tridents), and every gameplay value can be tuned without rebuilding the mod. Since 1.2.1, each lifesteal heal also pops a bouncing heart + a red "+N" HP indicator in the top-right corner of the health bar — a pure HUD draw, no potion effect.

- **Game:** Minecraft Java Edition 1.20.1
- **Loader:** Minecraft Forge 47.4.27 (loader range `[47,)`)
- **Java:** 17
- **Mod ID:** `lifesteal` (kept stable so existing worlds and `/effect` commands keep working)
- **Effect ID:** `lifesteal:lifesteal`
- **License:** MIT

---

## What it does

The effect is a *marker* effect — it has no per-tick behaviour of its own. All healing is delivered by a server-side `LivingDamageEvent` handler at `LOWEST` priority, which means earlier event listeners (protection mods, damage caps, immunities) can cancel an attack before lifesteal is considered. The damage value the handler reads is the final post-armor, post-potion, post-absorption number, so percentage-based healing reflects what the target actually lost.

The handler then:

1. Skips cancelled events and zero/negative damage.
2. Reads the config master toggle and minimum-damage threshold.
3. Identifies the attacker as the *causing* entity of the damage source (so player-fired projectiles count).
4. Filters by source type (melee always allowed; projectiles and other indirect sources gated by config).
5. Filters by target (optionally skips players and vanilla bosses).
6. Computes the heal from amplifier + optional damage-percentage bonus.
7. Applies an optional per-hit cap and clamps to the attacker's missing health.
8. Calls `Player.heal()` on the logical server; the client receives the resulting health sync.
9. (1.2.1+) Sends a server→client packet so the attacker's client can draw the HUD overlay — a bouncing heart and a "+N" HP popup in the top-right corner of the health bar. No potion effect is applied.

Because everything happens server-side, the effect behaves identically in single-player and on a dedicated server, and is not exploitable by clients.

---

## Installation

1. Install **Minecraft Forge 47.x** for 1.20.1 (https://files.minecraftforge.net/).
2. Drop the built `lifesteal-<version>.jar` into your instance's `mods/` folder.
3. Launch the game once. Forge writes `config/lifesteal-common.toml` — edit it and restart to apply changes.
4. Only the compiled `lifesteal-<version>.jar` belongs in `mods/` — Forge ignores source archives.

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

The config file is `config/lifesteal-common.toml`. Forge creates it on first launch with the defaults below. Edit the values and restart the world/server to apply changes. The file is heavily commented in-game; this section is a quick reference.

### `[general]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `enabled` | bool | `true` | Master toggle. When `false`, the effect is still registered (so existing commands don't error) but heals nothing. |

### `[healing]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `healMode` | enum (`FLAT`, `LINEAR`) | `FLAT` | How the amplifier maps onto the heal. `FLAT` reproduces the original 1.0.0 behaviour; `LINEAR` uses `base + amplifier * perAmplifier`. |
| `healBaseAmount` | double | `0.5` | Base heal in HP (1 HP = ½ heart). In `FLAT`, this is the heal at amplifier 0. In `LINEAR`, it is added to every amplifier level. |
| `healPerAmplifier` | double | `1.0` | `LINEAR` only: extra heal added per amplifier level. |
| `healPercentageOfDamage` | double | `0.0` | Optional bonus heal equal to this fraction of the damage actually dealt. `0.0` disables it; `0.25` heals an extra 25% of damage. Stacks with the base heal. Range `0.0`–`10.0`, so values above `1.0` (e.g. `1.5` = 150% of damage dealt) are valid. |
| `maxHealPerHit` | double | `0.0` | Hard cap on heal per single hit, in HP. `0.0` = uncapped. Still clamped to missing health when `respectMaxHealth` is true. |
| `amplifierCap` | int (0–255) | `255` | Clamps the amplifier before computing the heal. Vanilla stores it as 0–255. |
| `minDamageToTrigger` | double | `0.0` | Damage below this threshold (HP) does not trigger lifesteal. `0.0` = always trigger. |

### `[sources]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `allowProjectile` | bool | `true` | If `false`, only melee (`PLAYER_ATTACK`) attacks trigger lifesteal. Arrows, tridents, thrown items (snowballs, eggs) and fireballs are ignored. |
| `allowIndirect` | bool | `true` | If `false`, indirect sources that are *not* projectiles (thorns, TNT, etc.) are ignored. Projectiles are classified first, so this flag never overrides `allowProjectile`. |
| `blacklistBosses` | bool | `false` | If `true`, damaging the Ender Dragon, Wither, Elder Guardian, or Warden does not lifesteal. |
| `blacklistPlayers` | bool | `false` | If `true`, damaging other players does not lifesteal (PvP off for lifesteal). |

### `[limits]`

| Key | Type | Default | Description |
|---|---|---:|---|
| `respectMaxHealth` | bool | `true` | If `true`, the final heal is clamped to the attacker's missing health (no overheal). Leave `true` unless you run a mod that allows overhealing. |

### `[visual]` — HUD overlay (1.2.1+)

The 1.2.1 hotfix replaced the old Regeneration/Absorption approach with a **pure HUD overlay**: no potion effect is ever applied, so no "Regeneration" icon shows up in your inventory. Instead, when a lifesteal heal happens, the server sends a small packet to your client and the overlay draws a bouncing heart + a "+N" HP popup in the top-right corner of your health bar.

| Key | Type | Default | Description |
|---|---|---:|---|
| `overlayEnabled` | bool | `true` | Master toggle. When `false`, nothing is drawn (and no packet is sent). |
| `popupColor` | int (RGB) | `0xFF0000` | Color of the "+N" popup text as an RGB int. Default is red. Examples: `0x00FF00` green, `0xFFFF00` yellow, `0xFFA500` orange, `0xFFFFFF` white. |
| `popupDurationTicks` | int (10–200) | `40` | How long the "+N" popup stays visible, in ticks (20 = 1s). Default 40 (2s). |
| `popupRisePixels` | double (0–64) | `16.0` | How many pixels the popup rises (and fades) over its lifetime. |
| `heartBounceEnabled` | bool | `true` | When `true`, a small heart icon bounces above the health bar on each lifesteal heal — the same wobble feel natural hunger-regen gives. |
| `heartBounceDurationTicks` | int (2–60) | `10` | How long the heart-bounce lasts. Default 10 (0.5s) — short and snappy. |
| `popupShowDecimal` | bool | `false` | If `true`, popup shows the exact heal as a decimal (e.g. `+0.5`). If `false`, rounds to whole HP (e.g. `+1`). |
| `onlySelf` | bool | `true` | If `true`, only the player who landed the hit sees the overlay. If `false`, players within 32 blocks of the attacker (same dimension) also see the popup next to their own health bar. |

> **What changed from 1.2.0:** the old version briefly applied a vanilla Regeneration effect to fake the heart-bounce. That worked but dumped a "Regeneration" potion icon in your inventory, which nobody wanted. 1.2.1 rips that out entirely — the visual is now a custom HUD draw driven by a server→client packet. The actual lifesteal heal is unchanged.

### Example: a balanced RPG-style lifesteal

```toml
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

With this config: amplifier 0 heals `0.5 + 15% of damage`; amplifier 5 heals `0.5 + 5×0.5 + 15% of damage`; no hit heals more than 6 HP; bosses and other players are immune; and the heal never overheals.

---

## Build & Compatibility

### Prerequisites

- **JDK 17** (a full JDK, not just a JRE). Temurin 17 is recommended.
- Internet access for the first build (Gradle downloads Forge and Minecraft dev artifacts).

### Building locally

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

The output jar lands in:

```text
build/libs/lifesteal-<version>.jar
```

The included `gradlew` bootstraps Gradle 8.8 into `~/.gradle/manual` on first run; no separate Gradle install is needed. The `gradle/wrapper/gradle-wrapper.properties` file pins the same version for IDEs that prefer the standard wrapper layout.

### Continuous integration

The repo ships two GitHub Actions workflows under `.github/workflows/`:

- **`build.yml`** — runs on every push and pull request. Sets up JDK 17, caches Gradle, runs `./gradlew build`, and uploads the resulting jar as a build artifact.
- **`release.yml`** — publishing a release is a tag push: `git tag -a v1.2.3 -m "Lifesteal Effect 1.2.3" && git push origin v1.2.3`. It verifies the tag matches `mod_version` in `gradle.properties`, builds the jar, packages a source archive, extracts the matching `CHANGELOG.md` section as the release body, and attaches both files to the GitHub Release. It can also be run from the Actions tab with an explicit version. CurseForge and Modrinth upload steps are included but commented out; uncomment them and set the `CURSEFORGE_API_TOKEN` / `MODRINTH_API_TOKEN` repository secrets to enable.

### Compatibility notes

- **`mod_id` is intentionally kept as `lifesteal`.** Renaming it would break existing `/effect` commands and world save data that references `lifesteal:lifesteal`. Only the display name changed (to "Lifesteal Effect").
- The handler runs at `EventPriority.LOWEST`, so protection/immunity mods that cancel `LivingDamageEvent` will correctly suppress lifesteal for cancelled hits.
- The heal is delivered through `Player.heal()`, which respects the vanilla max-health attribute. Mods that raise max health (e.g. Apotheosis, Tough As Nails) are supported automatically.
- No third-party APIs are used; the mod depends only on Forge and Minecraft.

### Migrating to NeoForge (optional, not required)

Forge 1.20.1 and NeoForge 1.20.1 share most APIs. To produce a NeoForge build from this source:

1. In `build.gradle`, replace the `ForgeGradle` classpath with `net.neoforged.gradle:userdev:7.0.165` and the `minecraft` dependency with `net.neoforged:forge:1.20.1-47.1.0` (NeoForge's 1.20.1 line).
2. In `mods.toml`, change `modLoader="javafml"` to `modLoader="javafml"` (unchanged) and bump `loaderVersion` to the NeoForge range `[1,)`.
3. Replace `net.minecraftforge` imports used here (`FMLJavaModLoadingContext`, `Mod.EventBusSubscriber`, `ForgeConfigSpec`, `DeferredRegister`, `ForgeRegistries`) — all are present in NeoForge 1.20.1 under the same packages, so most files compile unchanged. On 1.20.4+ `ForgeConfigSpec` moves to `net.neoforged.neoforge.common`.
4. Re-run `./gradlew build`. The config file path stays `config/lifesteal-common.toml`.

This step is only needed if you want to ship a NeoForge-specific jar. For plain Forge 1.20.1, do nothing.

---

## Test checklist

1. Start Minecraft with Forge 47.4.27 and this mod installed.
2. Run `/effect give @s lifesteal:lifesteal infinite 0`.
3. Take some damage, then hit a living mob once. Confirm health rises by `0.5 HP` (¼ heart) — the default `healBaseAmount`.
4. Repeat with amplifier 1 and confirm `1 HP` is restored (default `FLAT` mode).
5. Repeat with amplifier 2 and confirm `2 HP` is restored.
6. Fire a player-owned arrow at a mob to verify projectile support.
7. Set `allowProjectile = false` in `config/lifesteal-common.toml`, restart, and confirm arrows no longer lifesteal.
8. Set `blacklistPlayers = true`, restart, hit another player, and confirm no heal.
9. Set `healPercentageOfDamage = 0.5`, restart, deal a large hit, and confirm the heal scales with damage.
10. Repeat steps 2–4 on a dedicated server to verify server-side synchronisation.
11. (1.2.1) With default config, hit a mob while on partial health and confirm: a bouncing heart + a red "+1" (or "+N") popup appears in the top-right corner of the health bar. Confirm **no** Regeneration icon appears in your inventory.
12. (1.2.1) Set `popupColor = 0x00FF00`, restart, hit a mob, and confirm the popup is now green.
13. (1.2.1) Set `overlayEnabled = false`, restart, hit a mob, and confirm no popup/heart appears (the heal still works).
14. (1.2.2) Set `onlySelf = false`, stand within 32 blocks of a second player, and confirm both screens show the popup. Move more than 32 blocks away and confirm the other player stops seeing it.
15. (1.2.2) Throw a snowball at a mob with `allowProjectile = true` and confirm it lifesteals; set `allowProjectile = false` and confirm it no longer does.
16. (1.2.3) Hit a mob, then immediately open your inventory (or Esc) while the "+N" popup is still fading — the popup must not draw over the GUI.
17. (1.2.3) With `respectMaxHealth = false` and `popupShowDecimal = false`, take damage to 18/20 HP and land a hit that would heal more than 2 HP: the popup shows the HP actually gained, not the full computed heal.
18. (1.2.3) With the default 0.5 HP heal, confirm the popup reads "+0.5" rather than "+0".
19. (1.2.3) Set `blacklistBosses = true`, hit a Warden, and confirm no heal/popup fires.

---

## Project layout

```text
LifestealEffect/
├─ build.gradle                 # ForgeGradle 6.0.24 build script
├─ gradle.properties            # MC/Forge/mod versions, mod metadata
├─ settings.gradle              # root project name = LifestealEffect
├─ gradlew / gradlew.bat        # Gradle 8.8 bootstrapper
├─ gradle/wrapper/              # standard wrapper properties
├─ .github/workflows/
│  ├─ build.yml                 # CI: build + upload jar on push/PR
│  └─ release.yml               # manual release: tag + GitHub Release
├─ src/main/java/com/hardysaint/lifesteal/
│  ├─ LifestealMod.java         # @Mod entry; registers effect + config + network
│  ├─ config/LifestealConfig.java  # ForgeConfigSpec (Common)
│  ├─ effect/ModEffects.java    # DeferredRegister for the effect
│  ├─ effect/LifestealEffect.java  # marker MobEffect (category + tint)
│  ├─ event/LifestealEvents.java   # server-side LivingDamageEvent handler
│  ├─ network/ModMessages.java     # SimpleChannel + packet registration
│  ├─ network/LifestealHealPacket.java  # server->client heal notification
│  ├─ network/ClientProxy.java     # dist-safe bridge to client visuals
│  └─ client/                      # CLIENT ONLY (Dist.CLIENT)
│     ├─ ClientLifestealVisuals.java  # active popup/bounce state
│     └─ LifestealOverlay.java        # HUD render: heart bounce + "+N" popup
└─ src/main/resources/
   ├─ META-INF/mods.toml        # mod metadata (displayName = Lifesteal Effect)
   ├─ pack.mcmeta               # resource pack format 15 (MC 1.20.1)
   ├─ icon.png                  # 128x128 mod logo (referenced by mods.toml)
   └─ assets/lifesteal/
      ├─ lang/en_us.json        # "effect.lifesteal.lifesteal" = "Lifesteal Effect"
      └─ textures/mob_effect/lifesteal.png  # 18x18 effect icon
```

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md). Highlights:

- **1.2.3** — HUD and config fixes: the popup no longer draws on top of open screens (inventory, chat, pause menu); it reports the HP actually restored instead of the requested heal, and small heals show "+0.5" instead of "+0"; popups stay inside the window at any GUI scale; `healPercentageOfDamage` accepts values above `1.0`; the Warden counts as a boss for `blacklistBosses`; the release workflow matches the exact changelog heading.
- **1.2.2** — Correctness and performance pass: the `onlySelf` option now actually works (nearby players see the popup when it is `false`); thrown items and fireballs are classified as projectiles; self-inflicted damage never lifesteals; the HUD overlay does one allocation-free pass per frame and no longer cuts the heart bounce short when its duration exceeds the popup's.
- **1.2.1** — Hotfix: removed the Regeneration/Absorption potion effects from 1.2.0 (no more "Regeneration" icon in your inventory). Replaced with a pure HUD overlay — a bouncing heart + a red "+N" HP popup in the top-right corner of the health bar, driven by a server→client packet. Fully config-driven (color, duration, rise, decimal vs rounded, only-self).
- **1.2.0** — Added golden-apple-style heart-bounce visual on every lifesteal heal (brief Regeneration effect, configurable duration/amplifier/particles), plus an optional Absorption effect for gold hearts. Both are config-driven and add no extra healing by default. *(Superseded by 1.2.1.)*
- **1.1.0** — Renamed display name to "Lifesteal Effect"; added a full Forge config (heal mode, base, per-amplifier, damage-percentage, caps, source/target filters); added GitHub Actions CI and release workflows; replaced the effect icon with the provided PNG (18×18) and added a 128×128 mod logo; rewrote documentation.
- **1.0.0** — Initial release. Single hardcoded lifesteal effect (amplifier 0 → 0.5 HP, amplifier N → N HP).

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). PRs that add config options, translations, or compatibility hooks are welcome. Bug reports should include the Forge version, the relevant slice of `config/lifesteal-common.toml`, and (if possible) a `latest.log` excerpt.

---

## License

MIT — see [LICENSE](LICENSE). Copyright © 2026 hardysaint.
