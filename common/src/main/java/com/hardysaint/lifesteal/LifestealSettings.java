package com.hardysaint.lifesteal;

/**
 * Immutable, loader-independent snapshot of every Lifesteal Effect setting.
 *
 * <p>Each platform owns its own configuration format (Forge/NeoForge TOML,
 * Fabric JSON) and translates it into one of these snapshots. All gameplay and
 * HUD code in {@code common} works exclusively against this type, so the three
 * loader builds share a single implementation of the effect.</p>
 *
 * <p>Values are grouped the way the config files group them. Use
 * {@link #defaults()} when a config file is missing or a value failed to read.</p>
 */
public record LifestealSettings(
        boolean enabled,
        Healing healing,
        Sources sources,
        Limits limits,
        Visual visual
) {

    /** How the amplifier maps onto the base heal. */
    public enum HealMode {
        /** Original 1.0.0 behaviour: amplifier 0 -> base, amplifier N -> N (N &gt; 0). */
        FLAT,
        /** Continuous: heal = base + amplifier * perAmplifier. */
        LINEAR
    }

    /** `[healing]` — how much a hit heals. */
    public record Healing(
            HealMode mode,
            double baseAmount,
            double perAmplifier,
            double percentageOfDamage,
            double maxPerHit,
            int amplifierCap,
            double minDamageToTrigger
    ) {
    }

    /** `[sources]` — which hits may trigger lifesteal. */
    public record Sources(
            boolean allowProjectile,
            boolean allowIndirect,
            boolean blacklistBosses,
            boolean blacklistPlayers
    ) {
    }

    /** `[limits]` — clamping of the final heal. */
    public record Limits(boolean respectMaxHealth) {
    }

    /** `[visual]` — the client-side HUD overlay. */
    public record Visual(
            boolean overlayEnabled,
            int popupColor,
            int popupDurationTicks,
            double popupRisePixels,
            boolean heartBounceEnabled,
            int heartBounceDurationTicks,
            boolean popupShowDecimal,
            boolean onlySelf
    ) {
    }

    /** Factory defaults, matching the shipped config files. */
    public static LifestealSettings defaults() {
        return new LifestealSettings(
                true,
                new Healing(HealMode.FLAT, 0.5, 1.0, 0.0, 0.0, 255, 0.0),
                new Sources(true, true, false, false),
                new Limits(true),
                new Visual(true, 0xFF0000, 40, 16.0, true, 10, false, true)
        );
    }
}
