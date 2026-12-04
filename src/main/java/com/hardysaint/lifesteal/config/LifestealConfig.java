package com.hardysaint.lifesteal.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Common-config for the Lifesteal Effect mod.
 *
 * <p>Forge writes the resolved file to {@code config/lifesteal-common.toml} on
 * first launch (server side, since the effect runs server-side). Every gameplay
 * value is tunable here so server owners can rebalance the effect without a
 * rebuild. Edit the file, then restart the world/server to apply changes.</p>
 *
 * <p>All numeric ranges are intentionally generous; clamp the inputs in code
 * rather than relying solely on the spec range so a malformed value never
 * throws at runtime.</p>
 */
public final class LifestealConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.EnumValue<HealMode> HEAL_MODE;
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

    /** How the amplifier maps onto the heal amount. */
    public enum HealMode {
        /** Original 1.0.0 behaviour: amplifier 0 -> base, amplifier N -> N (N &gt; 0). */
        FLAT,
        /** Continuous: heal = base + amplifier * perAmplifier. */
        LINEAR
    }

    static {
        BUILDER.comment(
                "Lifesteal Effect - common configuration",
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
                .defineEnum("healMode", HealMode.FLAT);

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
                .comment("When true, the player's health-bar hearts do a brief bounce on a lifesteal heal,",
                        "the same bounce natural hunger-regen produces. Purely cosmetic.")
                .define("heartBounceEnabled", true);

        VISUAL_HEART_BOUNCE_DURATION_TICKS = BUILDER
                .comment("How long the heart-bounce lasts, in ticks. Default 10 (0.5s) — short and snappy.")
                .defineInRange("heartBounceDurationTicks", 10, 2, 60);

        VISUAL_POPUP_SHOW_DECIMAL = BUILDER
                .comment("If true, the popup shows the exact heal as a decimal (e.g. '+0.5').",
                        "If false, it rounds to whole HP (e.g. '+1'). Default false for a clean look.")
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

    // --- Convenience accessors (resolve the ForgeConfigValue to a primitive once) ---

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static HealMode healMode() {
        return HEAL_MODE.get();
    }

    public static double healBaseAmount() {
        return HEAL_BASE_AMOUNT.get();
    }

    public static double healPerAmplifier() {
        return HEAL_PER_AMPLIFIER.get();
    }

    public static double healPercentageOfDamage() {
        return HEAL_PERCENTAGE_OF_DAMAGE.get();
    }

    public static double maxHealPerHit() {
        return MAX_HEAL_PER_HIT.get();
    }

    public static int amplifierCap() {
        return AMPLIFIER_CAP.get();
    }

    public static double minDamageToTrigger() {
        return MIN_DAMAGE_TO_TRIGGER.get();
    }

    public static boolean allowProjectile() {
        return ALLOW_PROJECTILE.get();
    }

    public static boolean allowIndirect() {
        return ALLOW_INDIRECT.get();
    }

    public static boolean blacklistBosses() {
        return BLACKLIST_BOSSES.get();
    }

    public static boolean blacklistPlayers() {
        return BLACKLIST_PLAYERS.get();
    }

    public static boolean respectMaxHealth() {
        return RESPECT_MAX_HEALTH.get();
    }

    public static boolean visualOverlayEnabled() {
        return VISUAL_OVERLAY_ENABLED.get();
    }

    public static int visualPopupColor() {
        return VISUAL_POPUP_COLOR.get();
    }

    public static int visualPopupDurationTicks() {
        return VISUAL_POPUP_DURATION_TICKS.get();
    }

    public static double visualPopupRisePixels() {
        return VISUAL_POPUP_RISE_PIXELS.get();
    }

    public static boolean visualHeartBounceEnabled() {
        return VISUAL_HEART_BOUNCE_ENABLED.get();
    }

    public static int visualHeartBounceDurationTicks() {
        return VISUAL_HEART_BOUNCE_DURATION_TICKS.get();
    }

    public static boolean visualPopupShowDecimal() {
        return VISUAL_POPUP_SHOW_DECIMAL.get();
    }

    public static boolean visualOnlySelf() {
        return VISUAL_ONLY_SELF.get();
    }
}
