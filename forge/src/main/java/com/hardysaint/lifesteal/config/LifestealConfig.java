package com.hardysaint.lifesteal.config;

import com.hardysaint.lifesteal.LifestealSettings;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Forge common-config for Lifesteal Effect.
 *
 * <p>Forge writes the resolved file to {@code config/lifesteal-common.toml} on
 * first launch (server side, since the effect runs server-side). Every gameplay
 * value is tunable here so server owners can rebalance the effect without a
 * rebuild. Edit the file, then restart the world/server to apply changes.</p>
 *
 * <p>The spec is translated into a loader-independent {@link LifestealSettings}
 * snapshot by {@link #settings()}; the shared {@code common} code only ever sees
 * that snapshot. Fabric has an equivalent JSON config — the option names are the
 * same, only the file format differs.</p>
 */
public final class LifestealConfig {
    /** Path of the file Forge writes, relative to the game directory. */
    public static final String CONFIG_LOCATION = "config/lifesteal-common.toml";

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.EnumValue<LifestealSettings.HealMode> HEAL_MODE;
    public static final ForgeConfigSpec.DoubleValue HEAL_BASE_AMOUNT;
    public static final ForgeConfigSpec.DoubleValue HEAL_PER_AMPLIFIER;
    public static final ForgeConfigSpec.DoubleValue HEAL_PERCENTAGE_OF_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue MAX_HEAL_PER_HIT;
    public static final ForgeConfigSpec.IntValue AMPLIFIER_CAP;
    public static final ForgeConfigSpec.DoubleValue MIN_DAMAGE_TO_TRIGGER;
    public static final ForgeConfigSpec.BooleanValue ALLOW_PROJECTILE;
    public static final ForgeConfigSpec.BooleanValue ALLOW_INDIRECT;
    public static final ForgeConfigSpec.BooleanValue BLACKLIST_BOSSES;
    public static final ForgeConfigSpec.BooleanValue BLACKLIST_PLAYERS;
    public static final ForgeConfigSpec.BooleanValue RESPECT_MAX_HEALTH;

    public static final ForgeConfigSpec.BooleanValue VISUAL_OVERLAY_ENABLED;
    public static final ForgeConfigSpec.IntValue VISUAL_POPUP_COLOR;
    public static final ForgeConfigSpec.IntValue VISUAL_POPUP_DURATION_TICKS;
    public static final ForgeConfigSpec.DoubleValue VISUAL_POPUP_RISE_PIXELS;
    public static final ForgeConfigSpec.BooleanValue VISUAL_HEART_BOUNCE_ENABLED;
    public static final ForgeConfigSpec.IntValue VISUAL_HEART_BOUNCE_DURATION_TICKS;
    public static final ForgeConfigSpec.BooleanValue VISUAL_POPUP_SHOW_DECIMAL;
    public static final ForgeConfigSpec.BooleanValue VISUAL_ONLY_SELF;

    static {
        BUILDER.comment(
                "Lifesteal Effect - common configuration (Forge / NeoForge build)",
                "Restart the world/server after editing. Healing, source and limit options are read",
                "server-side; the [visual] options are also read by each client that draws the HUD",
                "overlay, and the server uses overlayEnabled as a master switch for the packets."
        ).push("general");

        ENABLED = BUILDER
                .comment("Master toggle. When false the effect is registered but heals nothing.")
                .define("enabled", true);

        BUILDER.pop().push("healing");

        HEAL_MODE = BUILDER
                .comment(
                        "How amplifier maps to heal amount.",
                        "FLAT    = amplifier 0 heals HEAL_BASE_AMOUNT, amplifier N heals N (original behaviour).",
                        "LINEAR  = heal = HEAL_BASE_AMOUNT + amplifier * HEAL_PER_AMPLIFIER."
                )
                .defineEnum("healMode", LifestealSettings.HealMode.FLAT);

        HEAL_BASE_AMOUNT = BUILDER
                .comment("Heal amount (in HP, 1 HP = half a heart) used as the base.",
                        "FLAT:   the heal when amplifier == 0.",
                        "LINEAR: the heal when amplifier == 0; added to every amplifier level.")
                .defineInRange("healBaseAmount", 0.5, 0.0, Double.MAX_VALUE);

        HEAL_PER_AMPLIFIER = BUILDER
                .comment("LINEAR mode only: extra heal added per amplifier level.")
                .defineInRange("healPerAmplifier", 1.0, 0.0, Double.MAX_VALUE);

        HEAL_PERCENTAGE_OF_DAMAGE = BUILDER
                .comment("Optional bonus heal equal to this fraction of the damage actually dealt.",
                        "0.0 disables it. 0.25 = heal an extra 25% of damage dealt. Stacks with the base heal.",
                        "Values above 1.0 are allowed (e.g. 1.5 heals 150% of damage dealt).")
                .defineInRange("healPercentageOfDamage", 0.0, 0.0, 10.0);

        MAX_HEAL_PER_HIT = BUILDER
                .comment("Hard cap on heal per single hit, in HP. 0.0 = uncapped.",
                        "Still clamped to the attacker's missing health when RESPECT_MAX_HEALTH is true.")
                .defineInRange("maxHealPerHit", 0.0, 0.0, Double.MAX_VALUE);

        AMPLIFIER_CAP = BUILDER
                .comment("Clamps the effect amplifier before computing the heal. Vanilla stores it as 0-255.")
                .defineInRange("amplifierCap", 255, 0, 255);

        MIN_DAMAGE_TO_TRIGGER = BUILDER
                .comment("Damage below this threshold (in HP) does not trigger lifesteal. 0.0 = always trigger.")
                .defineInRange("minDamageToTrigger", 0.0, 0.0, Double.MAX_VALUE);

        BUILDER.pop().push("sources");

        ALLOW_PROJECTILE = BUILDER
                .comment("If false, only melee (PLAYER_ATTACK) attacks trigger lifesteal.",
                        "Projectiles (arrows, tridents, thrown items such as snowballs/eggs, fireballs) are ignored.")
                .define("allowProjectile", true);

        ALLOW_INDIRECT = BUILDER
                .comment("If false, indirect damage sources that are not projectiles (thorns, TNT, etc.) are ignored.",
                        "Projectiles are classified first — allowProjectile gates those, this flag gates everything else.")
                .define("allowIndirect", true);

        BLACKLIST_BOSSES = BUILDER
                .comment("If true, damaging vanilla bosses (Ender Dragon, Wither, Elder Guardian, Warden) does not lifesteal.")
                .define("blacklistBosses", false);

        BLACKLIST_PLAYERS = BUILDER
                .comment("If true, damaging other players does not lifesteal (PvP).")
                .define("blacklistPlayers", false);

        BUILDER.pop().push("limits");

        RESPECT_MAX_HEALTH = BUILDER
                .comment("If true, the final heal is clamped to the attacker's missing health (no overheal).",
                        "Leave true unless you have a mod that allows overhealing.")
                .define("respectMaxHealth", true);

        BUILDER.pop().push("visual");

        VISUAL_OVERLAY_ENABLED = BUILDER
                .comment("Master toggle for the lifesteal HUD overlay.",
                        "When true, a lifesteal heal shows a bouncing heart indicator (like natural",
                        "hunger-regen) and a '+N' HP popup in the top-right corner of the health bar.",
                        "This is purely visual — NO potion effect is applied, so no 'Regeneration' icon",
                        "appears in your inventory. The actual heal is unchanged.")
                .define("overlayEnabled", true);

        VISUAL_POPUP_COLOR = BUILDER
                .comment("Color of the '+N' HP popup text as an RGB int (0xRRGGBB).",
                        "Default 0xFF0000 = red. Examples: 0x00FF00 green, 0xFFFF00 yellow, 0xFFA500 orange,",
                        "0xFFFFFF white. Enter as a plain decimal (e.g. 16711680 for red) or hex in the file",
                        "with a 0x prefix (Forge TOML accepts 0xFF0000).")
                .defineInRange("popupColor", 0xFF0000, 0x000000, 0xFFFFFF);

        VISUAL_POPUP_DURATION_TICKS = BUILDER
                .comment("How long the '+N' popup stays visible, in ticks (20 ticks = 1 second). Default 40 (2s).")
                .defineInRange("popupDurationTicks", 40, 10, 200);

        VISUAL_POPUP_RISE_PIXELS = BUILDER
                .comment("How many pixels the '+N' popup rises (and fades) over its lifetime. Default 16.")
                .defineInRange("popupRisePixels", 16.0, 0.0, 64.0);

        VISUAL_HEART_BOUNCE_ENABLED = BUILDER
                .comment("When true, a small heart icon bounces above your health bar on a lifesteal heal.",
                        "Purely cosmetic.")
                .define("heartBounceEnabled", true);

        VISUAL_HEART_BOUNCE_DURATION_TICKS = BUILDER
                .comment("How long the heart-bounce lasts, in ticks. Default 10 (0.5s) — short and snappy.")
                .defineInRange("heartBounceDurationTicks", 10, 2, 60);

        VISUAL_POPUP_SHOW_DECIMAL = BUILDER
                .comment("If true, the popup shows the exact heal as a decimal (e.g. '+0.5').",
                        "If false, it rounds to whole HP (e.g. '+1'), falling back to one decimal when the",
                        "heal is too small to round up (a 0.5 HP heal shows '+0.5', never '+0').")
                .define("popupShowDecimal", false);

        VISUAL_ONLY_SELF = BUILDER
                .comment("If true, the overlay only shows for the player who landed the lifesteal hit.",
                        "If false, players within 32 blocks of the attacker in the same dimension also see the popup",
                        "on their own HUD (each client draws it next to its own health bar).",
                        "Default true — only your own lifesteal pops up on your screen.")
                .define("onlySelf", true);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private LifestealConfig() {
    }

    /**
     * @return true once Forge has loaded the config file. Queries before that
     *         point throw {@link IllegalStateException}, which is how Forge
     *         signals "not loaded yet".
     */
    public static boolean isLoaded() {
        try {
            ENABLED.get();
            return true;
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    /**
     * Reads the current config values into the loader-independent snapshot the
     * shared gameplay and HUD code consume.
     *
     * <p>Called per damage event / per HUD frame, so a config edit picked up by
     * Forge applies immediately without a restart.</p>
     */
    public static LifestealSettings settings() {
        try {
            return readSettings();
        } catch (IllegalStateException notLoadedYet) {
            // Forge throws when a value is queried before the config file has been
            // loaded (e.g. a static initialiser touching an accessor during startup).
            // Falling back to the defaults keeps the mod quiet instead of crashing.
            return LifestealSettings.defaults();
        }
    }

    private static LifestealSettings readSettings() {
        return new LifestealSettings(
                ENABLED.get(),
                new LifestealSettings.Healing(
                        HEAL_MODE.get(),
                        HEAL_BASE_AMOUNT.get(),
                        HEAL_PER_AMPLIFIER.get(),
                        HEAL_PERCENTAGE_OF_DAMAGE.get(),
                        MAX_HEAL_PER_HIT.get(),
                        AMPLIFIER_CAP.get(),
                        MIN_DAMAGE_TO_TRIGGER.get()
                ),
                new LifestealSettings.Sources(
                        ALLOW_PROJECTILE.get(),
                        ALLOW_INDIRECT.get(),
                        BLACKLIST_BOSSES.get(),
                        BLACKLIST_PLAYERS.get()
                ),
                new LifestealSettings.Limits(RESPECT_MAX_HEALTH.get()),
                new LifestealSettings.Visual(
                        VISUAL_OVERLAY_ENABLED.get(),
                        VISUAL_POPUP_COLOR.get(),
                        VISUAL_POPUP_DURATION_TICKS.get(),
                        VISUAL_POPUP_RISE_PIXELS.get(),
                        VISUAL_HEART_BOUNCE_ENABLED.get(),
                        VISUAL_HEART_BOUNCE_DURATION_TICKS.get(),
                        VISUAL_POPUP_SHOW_DECIMAL.get(),
                        VISUAL_ONLY_SELF.get()
                )
        );
    }
}
