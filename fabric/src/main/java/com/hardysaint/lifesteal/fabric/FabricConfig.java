package com.hardysaint.lifesteal.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.hardysaint.lifesteal.LifestealSettings;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fabric configuration, stored as {@code config/lifesteal.json5}.
 *
 * <p>Fabric has no built-in config API, so this is a small Gson-backed file with
 * a hand-written default and a comment-tolerant reader: {@code //} line comments
 * and {@code /* *}{@code /} block comments are stripped before parsing, and
 * trailing commas are tolerated. That keeps the file self-documenting without
 * pulling in a JSON5 dependency.</p>
 *
 * <p>Option names and defaults mirror the Forge/NeoForge TOML so the three builds
 * behave identically. A {@code config/lifesteal.json} written by 1.2.4 or older
 * is still read, and is migrated to JSON5 on first load.</p>
 */
public final class FabricConfig {

    public static final String FILE_NAME = "lifesteal.json5";
    private static final String LEGACY_FILE_NAME = "lifesteal.json";

    private static final Logger LOGGER = LoggerFactory.getLogger("lifesteal");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    private static final Path LEGACY_PATH = FabricLoader.getInstance().getConfigDir().resolve(LEGACY_FILE_NAME);

    private static final String HEADER = """
            // Lifesteal Effect — Fabric configuration
            //
            // Restart the game (or run /lifesteal reload) after editing.
            // Comments are allowed: // to end of line, or /* ... */.
            // Option names and defaults match the Forge/NeoForge TOML.
            //
            """;

    private static Data data = new Data();
    /** Snapshot handed to the shared code; rebuilt whenever the file is (re)loaded. */
    private static LifestealSettings cached = LifestealSettings.defaults();
    private static boolean lastLoadOk = true;

    private FabricConfig() {
    }

    /** Loads the config, writing a commented default file when none exists yet. */
    public static synchronized void load() {
        lastLoadOk = read();
    }

    /** @return true when the most recent {@link #load()} succeeded. */
    public static synchronized boolean lastLoadSucceeded() {
        return lastLoadOk;
    }

    /** Config path relative to the game directory, for command output. */
    public static String displayLocation() {
        return "config/" + FILE_NAME;
    }

    private static boolean read() {
        try {
            Path source = Files.exists(PATH) ? PATH : (Files.exists(LEGACY_PATH) ? LEGACY_PATH : null);
            if (source == null) {
                return writeDefault();
            }
            String json = stripComments(Files.readString(source, StandardCharsets.UTF_8));
            Data parsed = GSON.fromJson(json, Data.class);
            if (parsed == null) {
                throw new JsonSyntaxException("empty config file");
            }
            parsed.normalize();
            data = parsed;
            cached = data.toSettings();

            if (source.equals(LEGACY_PATH)) {
                // Migrate the 1.2.4-and-older JSON file to the JSON5 name. The old file
                // is left in place so a downgrade still finds its settings.
                LOGGER.info("[lifesteal] Migrating {} to {}", LEGACY_FILE_NAME, FILE_NAME);
                writeFile();
            }
            return true;
        } catch (IOException | RuntimeException e) {
            // Never let a broken config take the game down: keep the values already in
            // use, log loudly, and leave the bad file on disk for the user to fix.
            LOGGER.error("[lifesteal] Could not read {} — keeping the previous settings", PATH, e);
            return false;
        }
    }

    private static boolean writeDefault() {
        data = new Data();
        cached = data.toSettings();
        return writeFile();
    }

    private static boolean writeFile() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, HEADER + GSON.toJson(data) + System.lineSeparator(), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            LOGGER.error("[lifesteal] Could not write {}", PATH, e);
            return false;
        }
    }

    /**
     * Strips {@code //} and {@code /* *}{@code /} comments (outside string
     * literals) and trailing commas, so the file can be written with comments
     * while still being valid JSON for Gson.
     */
    static String stripComments(String input) {
        StringBuilder out = new StringBuilder(input.length());
        boolean inString = false;
        boolean escaped = false;
        boolean lineComment = false;
        boolean blockComment = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (lineComment) {
                if (c == '\n') {
                    lineComment = false;
                    out.append(c);
                }
                continue;
            }
            if (blockComment) {
                if (c == '*' && i + 1 < input.length() && input.charAt(i + 1) == '/') {
                    blockComment = false;
                    i++;
                }
                continue;
            }
            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(c);
                continue;
            }
            if (c == '/' && i + 1 < input.length() && input.charAt(i + 1) == '/') {
                lineComment = true;
                i++;
                continue;
            }
            if (c == '/' && i + 1 < input.length() && input.charAt(i + 1) == '*') {
                blockComment = true;
                i++;
                continue;
            }
            out.append(c);
        }

        return out.toString().replaceAll(",(\\s*[}\\]])", "$1");
    }

    /** Current values as the loader-independent snapshot the shared code consumes. */
    public static LifestealSettings settings() {
        return cached;
    }

    /** On-disk shape of the file. Field names are the option names. */
    private static final class Data {
        boolean enabled = true;
        HealingSection healing = new HealingSection();
        SourcesSection sources = new SourcesSection();
        LimitsSection limits = new LimitsSection();
        VisualSection visual = new VisualSection();

        void normalize() {
            if (healing == null) {
                healing = new HealingSection();
            }
            if (sources == null) {
                sources = new SourcesSection();
            }
            if (limits == null) {
                limits = new LimitsSection();
            }
            if (visual == null) {
                visual = new VisualSection();
            }
            healing.normalize();
            visual.normalize();
        }

        LifestealSettings toSettings() {
            return new LifestealSettings(
                    enabled,
                    new LifestealSettings.Healing(
                            healing.healMode,
                            healing.healBaseAmount,
                            healing.healPerAmplifier,
                            healing.healPercentageOfDamage,
                            healing.maxHealPerHit,
                            healing.amplifierCap,
                            healing.minDamageToTrigger
                    ),
                    new LifestealSettings.Sources(
                            sources.allowProjectile,
                            sources.allowIndirect,
                            sources.blacklistBosses,
                            sources.blacklistPlayers
                    ),
                    new LifestealSettings.Limits(limits.respectMaxHealth),
                    new LifestealSettings.Visual(
                            visual.overlayEnabled,
                            visual.popupColor,
                            visual.popupDurationTicks,
                            visual.popupRisePixels,
                            visual.heartBounceEnabled,
                            visual.heartBounceDurationTicks,
                            visual.popupShowDecimal,
                            visual.onlySelf
                    )
            );
        }
    }

    private static final class HealingSection {
        LifestealSettings.HealMode healMode = LifestealSettings.HealMode.FLAT;
        double healBaseAmount = 0.5;
        double healPerAmplifier = 1.0;
        double healPercentageOfDamage = 0.0;
        double maxHealPerHit = 0.0;
        int amplifierCap = 255;
        double minDamageToTrigger = 0.0;

        void normalize() {
            if (healMode == null) {
                healMode = LifestealSettings.HealMode.FLAT;
            }
            healBaseAmount = Math.max(0.0, healBaseAmount);
            healPerAmplifier = Math.max(0.0, healPerAmplifier);
            healPercentageOfDamage = Math.max(0.0, Math.min(10.0, healPercentageOfDamage));
            maxHealPerHit = Math.max(0.0, maxHealPerHit);
            amplifierCap = Math.max(0, Math.min(255, amplifierCap));
            minDamageToTrigger = Math.max(0.0, minDamageToTrigger);
        }
    }

    private static final class SourcesSection {
        boolean allowProjectile = true;
        boolean allowIndirect = true;
        boolean blacklistBosses = false;
        boolean blacklistPlayers = false;
    }

    private static final class LimitsSection {
        boolean respectMaxHealth = true;
    }

    private static final class VisualSection {
        boolean overlayEnabled = true;
        int popupColor = 0xFF0000;
        int popupDurationTicks = 40;
        double popupRisePixels = 16.0;
        boolean heartBounceEnabled = true;
        int heartBounceDurationTicks = 10;
        boolean popupShowDecimal = false;
        boolean onlySelf = true;

        void normalize() {
            popupColor = popupColor & 0xFFFFFF;
            popupDurationTicks = Math.max(10, Math.min(200, popupDurationTicks));
            popupRisePixels = Math.max(0.0, Math.min(64.0, popupRisePixels));
            heartBounceDurationTicks = Math.max(2, Math.min(60, heartBounceDurationTicks));
        }
    }
}
