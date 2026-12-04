package com.hardysaint.lifesteal.client;

import com.hardysaint.lifesteal.config.LifestealConfig;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * Client-side state for the lifesteal HUD overlay.
 *
 * <p>Receives heal notifications from the server (via {@code LifestealHealPacket})
 * and exposes the currently-active "popup" + "heart bounce" so the
 * {@link LifestealOverlay} can render them. All access is on the client render
 * thread; the queue is small and short-lived.</p>
 */
public final class ClientLifestealVisuals {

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

    private ClientLifestealVisuals() {
    }

    /**
     * Called from the packet handler on the client thread when the server
     * reports a lifesteal heal for this player.
     */
    public static void onLifestealHeal(float healAmount) {
        Component label = Component.literal(formatHeal(healAmount));
        ACTIVE.addLast(new HealEvent(healAmount, System.currentTimeMillis(), label));
        while (ACTIVE.size() > MAX_EVENTS) {
            ACTIVE.removeFirst();
        }
    }

    /** Deque of currently-active heal events (oldest first). */
    public static Deque<HealEvent> active() {
        return ACTIVE;
    }

    /** Removes all active popups (used when toggling the overlay off). */
    public static void clear() {
        ACTIVE.clear();
    }

    /**
     * Formats the heal for display. The decimal-vs-rounded choice is baked in
     * when the heal arrives, so a config edit applies to the next hit.
     */
    private static String formatHeal(float hp) {
        if (!LifestealConfig.visualPopupShowDecimal()) {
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
