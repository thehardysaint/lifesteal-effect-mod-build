#!/usr/bin/env bash
# Verifies that a built Lifesteal Effect jar actually contains what the loader
# needs, that the shared (common) classes made it in, and that the metadata
# declares the right version and dependency range.
#
#   ./scripts/verify-jar.sh <jar> <forge|neoforge|fabric> <version>
#
# Exits non-zero (with a GitHub Actions ::error:: annotation) on any mismatch,
# so a green CI run is proof the artifact is well formed.
set -euo pipefail

jar="${1:?usage: verify-jar.sh <jar> <loader> <version>}"
loader="${2:?usage: verify-jar.sh <jar> <loader> <version>}"
version="${3:?usage: verify-jar.sh <jar> <loader> <version>}"

fail() {
  echo "::error::$*"
  exit 1
}

[ -f "$jar" ] || fail "missing jar: $jar"

entries="$(unzip -Z1 "$jar")"

has() {
  printf '%s\n' "$entries" | grep -qx "$1"
}

# --- Shared classes/assets that every loader build must contain --------------
for required in \
  "com/hardysaint/lifesteal/LifestealHealer.class" \
  "com/hardysaint/lifesteal/LifestealSettings.class" \
  "com/hardysaint/lifesteal/effect/LifestealEffect.class" \
  "com/hardysaint/lifesteal/client/LifestealHud.class" \
  "com/hardysaint/lifesteal/client/HealPopups.class" \
  "com/hardysaint/lifesteal/command/LifestealCommand.class" \
  "com/hardysaint/lifesteal/command/LifestealCommand\$Access.class" \
  "com/hardysaint/lifesteal/command/LifestealCommand\$ReloadResult.class" \
  "assets/lifesteal/lang/en_us.json" \
  "assets/lifesteal/textures/mob_effect/lifesteal.png" \
  "icon.png" \
  "pack.mcmeta"; do
  has "$required" || fail "$jar is missing $required"
done

# The command's user-facing strings must ship too, or it prints raw keys in game.
unzip -p "$jar" assets/lifesteal/lang/en_us.json | grep -q '"lifesteal.command.status.title"' \
  || fail "$jar lang file is missing the /lifesteal command strings"

case "$loader" in
  forge|neoforge)
    has "META-INF/mods.toml" || fail "$jar is missing META-INF/mods.toml"
    has "com/hardysaint/lifesteal/LifestealMod.class" || fail "$jar is missing the Forge @Mod entry point"
    has "com/hardysaint/lifesteal/config/LifestealConfig.class" || fail "$jar is missing LifestealConfig"
    has "com/hardysaint/lifesteal/event/LifestealEvents.class" || fail "$jar is missing LifestealEvents"
    has "com/hardysaint/lifesteal/client/LifestealOverlay.class" || fail "$jar is missing LifestealOverlay"
    has "com/hardysaint/lifesteal/network/ModMessages.class" || fail "$jar is missing ModMessages"
    has "com/hardysaint/lifesteal/command/ForgeCommands.class" || fail "$jar is missing the /lifesteal command registration"

    toml="$(unzip -p "$jar" META-INF/mods.toml)"
    printf '%s\n' "--- mods.toml ---" "$toml" "-----------------"
    # Allow optional whitespace around "=" so a formatting change in the template
    # cannot silently pass.
    printf '%s\n' "$toml" | grep -qE "^[[:space:]]*version[[:space:]]*=[[:space:]]*\"${version}\"" \
      || fail "mods.toml does not declare version ${version}"
    printf '%s\n' "$toml" | grep -q 'modLoader="javafml"' \
      || fail "mods.toml is missing modLoader=\"javafml\""
    if [ "$loader" = "forge" ]; then
      # The Forge jar must not advertise itself to NeoForge 1.20.1 (which only
      # reports forge 47.1.106) — it requires the current 47.4.x API.
      printf '%s\n' "$toml" | grep -q 'versionRange="\[47\.4\.27,)"' \
        || fail "forge mods.toml should require Forge [47.4.27,)"
    else
      # The NeoForge jar must accept NeoForge 1.20.1's reported forge 47.1.106.
      printf '%s\n' "$toml" | grep -q 'versionRange="\[47\.1\.3,)"' \
        || fail "neoforge mods.toml should require Forge [47.1.3,)"
      printf '%s\n' "$toml" | grep -q 'displayName="Lifesteal Effect (NeoForge)"' \
        || fail "neoforge mods.toml should be labelled (NeoForge)"
    fi
    ;;

  fabric)
    has "fabric.mod.json" || fail "$jar is missing fabric.mod.json"
    has "lifesteal.mixins.json" || fail "$jar is missing lifesteal.mixins.json"
    has "lifesteal.refmap.json" || fail "$jar is missing the generated mixin refmap"
    has "com/hardysaint/lifesteal/fabric/LifestealFabric.class" || fail "$jar is missing the Fabric initializer"
    has "com/hardysaint/lifesteal/fabric/LifestealFabricClient.class" || fail "$jar is missing the Fabric client initializer"
    has "com/hardysaint/lifesteal/fabric/mixin/LivingEntityMixin.class" || fail "$jar is missing the damage mixin"
    has "com/hardysaint/lifesteal/fabric/FabricConfig.class" || fail "$jar is missing FabricConfig"
    has "com/hardysaint/lifesteal/fabric/FabricCommands.class" || fail "$jar is missing the /lifesteal command registration"

    fmj="$(unzip -p "$jar" fabric.mod.json)"
    printf '%s\n' "--- fabric.mod.json ---" "$fmj" "-----------------------"
    # Parse the JSON rather than grepping it, so formatting cannot mask a wrong
    # version or mod id.
    printf '%s\n' "$fmj" | python3 -c '
import json, sys
expected_version, expected_id = sys.argv[1], sys.argv[2]
try:
    data = json.load(sys.stdin)
except Exception as exc:  # noqa: BLE001
    print("::error::fabric.mod.json is not valid JSON: %s" % exc)
    sys.exit(1)
if data.get("version") != expected_version:
    print("::error::fabric.mod.json declares version %r, expected %r"
          % (data.get("version"), expected_version))
    sys.exit(1)
if data.get("id") != expected_id:
    print("::error::fabric.mod.json declares id %r, expected %r"
          % (data.get("id"), expected_id))
    sys.exit(1)
' "${version}" "lifesteal" \
      || fail "fabric.mod.json metadata check failed"
    # The refmap must actually map the mixin's official-mapping target.
    if ! unzip -p "$jar" lifesteal.refmap.json | grep -q "actuallyHurt"; then
      fail "lifesteal.refmap.json has no mapping for actuallyHurt — the mixin would not apply in production"
    fi
    ;;

  *)
    fail "unknown loader: $loader"
    ;;
esac

echo "OK: $jar ($loader ${version}) passed content verification"
