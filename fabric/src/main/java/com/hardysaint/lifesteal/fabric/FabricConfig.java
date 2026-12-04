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
 * Fabric configuration, stored as {@code config/lifesteal.json}.
 *
 * <p>Fabric has no built-in config API, so this is a small Gson-backed JSON file
 * written with defaults on first launch. The option names and defaults mirror
 * the Forge/NeoForge TOML so the three builds behave identically; only the file
 * format (JSON instead of TOML) and the location differ. Edit the file and
 * restart the game/server to apply changes.</p>
 */
public final class FabricConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("lifesteal");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Path PATH =
            FabricLoader.getInstance().getConfigDir().resolve("lifesteal.json");

    private static Data data = new Data();
    /** Snapshot handed to the shared code; rebuilt whenever the file is (re)loaded. */
    private static LifestealSettings cached = LifestealSettings.defaults();

    private FabricConfig() {
    }

    /** Loads the config, writing a default file when none exists yet. */
    public static synchronized void load() {
        try {
            if (Files.notExists(PATH)) {
                save();
                return;
            }
            String json = Files.readString(PATH, StandardCharsets.UTF_8);
            Data parsed = GSON.fromJson(json, Data.class);
            if (parsed == null) {
                throw new JsonSyntaxException("empty config file");
            }
            parsed.normalize();
            data = parsed;
            cached = data.toSettings();
        } catch (IOException | JsonSyntaxException e) {
            // Never let a broken config take the game down: keep the defaults,
            // log loudly, and leave the bad file on disk for the user to fix.
            LOGGER.error("[lifesteal] Could not read {} — using defaults", PATH, e);
            data = new Data();
            cached = LifestealSettings.defaults();
        }
    }

    /** Writes the current config (used for the initial default file). */
    public static synchronized void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(data), StandardCharsets.UTF_8);
            cached = data.toSettings();
        } catch (IOException e) {
            LOGGER.error("[lifesteal] Could not write {}", PATH, e);
        }
    }

    /**
     * Current values as the loader-independent snapshot the shared code consumes.
     *
     * <p>Cached: the snapshot is rebuilt when the file is loaded or saved, so the
     * per-hit and per-frame callers do not allocate anything.</p>
     */
    public static LifestealSettings settings() {
        return cached;
    }

    /** On-disk shape of the JSON file. Field names are the option names. */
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
