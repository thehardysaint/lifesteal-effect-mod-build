package com.hardysaint.lifesteal.client;

import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * Loader-independent client state for the lifesteal HUD overlay.
 *
 * <p>Heal notifications arrive from the server (Forge/NeoForge packet or Fabric
 * custom payload) and are queued here; {@link LifestealHud} renders them. All
 * access is on the client render thread, and the queue is small and short-lived.</p>
 */
public final class HealPopups {

    /** A single heal popup event. */
    public static final class HealEvent {
        public final float healAmount;
        /** Wall-clock millis when this event was created. */
        public final long startMillis;
        /**
         * Pre-formatted "+N" label. Built once when the packet arrives so the
         * render loop never allocates a String/Component per frame.
         */
        public final Component label;

        HealEvent(float healAmount, long startMillis, Component label) {
            this.healAmount = healAmount;
            this.startMillis = startMillis;
            this.label = label;
        }

        /** Milliseconds since this event was created. Never negative, so a wall-clock jump cannot freeze a popup. */
        public long ageMillis(long now) {
            return Math.max(0L, now - startMillis);
        }
    }

    private static final Deque<HealEvent> ACTIVE = new ArrayDeque<>();
    private static final int MAX_EVENTS = 4;

    private HealPopups() {
    }

    /**
     * Queues a popup for a heal. Called on the client thread when the server
     * reports a lifesteal heal.
     */
    public static void push(float healAmount, boolean showDecimal) {
        Component label = Component.literal(formatHeal(healAmount, showDecimal));
        ACTIVE.addLast(new HealEvent(healAmount, System.currentTimeMillis(), label));
        while (ACTIVE.size() > MAX_EVENTS) {
            ACTIVE.removeFirst();
        }
    }

    /** Deque of currently-active heal events (oldest first). */
    public static Deque<HealEvent> active() {
        return ACTIVE;
    }

    /** Removes all active popups (used when the overlay is toggled off). */
    public static void clear() {
        ACTIVE.clear();
    }

    private static String formatHeal(float hp, boolean showDecimal) {
        if (!showDecimal) {
            long rounded = Math.round(hp);
            // A small heal (e.g. the default 0.5 HP) rounds to 0. Showing "+0"
            // looked like a bug, so fall through to the decimal form instead.
            if (rounded > 0L) {
                return "+" + rounded;
            }
        }
        return "+" + String.format(Locale.ROOT, "%.1f", hp);
    }
}
