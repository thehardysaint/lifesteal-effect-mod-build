package com.hardysaint.lifesteal.client;

import java.util.ArrayDeque;
import java.util.Deque;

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

        HealEvent(float healAmount, long startMillis) {
            this.healAmount = healAmount;
            this.startMillis = startMillis;
        }

        /** Milliseconds since this event was created. */
        public long ageMillis(long now) {
            return now - startMillis;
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
        ACTIVE.addLast(new HealEvent(healAmount, System.currentTimeMillis()));
        while (ACTIVE.size() > MAX_EVENTS) {
            ACTIVE.removeFirst();
        }
    }

    /** Deque of currently-active heal events (oldest first). */
    public static Deque<HealEvent> active() {
        return ACTIVE;
    }

    /** True if at least one heal popup is still on screen. */
    public static boolean hasActive() {
        return !ACTIVE.isEmpty();
    }

    /** Removes all active popups (used when toggling the overlay off). */
    public static void clear() {
        ACTIVE.clear();
    }
}
