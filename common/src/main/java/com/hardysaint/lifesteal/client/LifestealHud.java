package com.hardysaint.lifesteal.client;

import com.hardysaint.lifesteal.LifestealSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Deque;
import java.util.Iterator;

/**
 * Loader-independent renderer for the lifesteal HUD overlay.
 *
 * <p>Draws, in the top-right corner of the player's health-bar row:</p>
 * <ul>
 *   <li>a bouncing heart icon (the same wobble feel natural hunger-regen gives), and</li>
 *   <li>a "+N" HP popup that rises a few pixels and fades out over its lifetime.</li>
 * </ul>
 *
 * <p>This is purely a HUD draw — no potion effect is applied, so the player's
 * inventory never shows a "Regeneration" icon. The actual heal already happened
 * server-side; this just makes it feel good to land.</p>
 *
 * <p>Each loader registers its own HUD callback (Forge/NeoForge
 * {@code RegisterGuiOverlaysEvent}, Fabric {@code HudRenderCallback}) and calls
 * {@link #render} from it.</p>
 */
public final class LifestealHud {

    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    /** Heart sprite in icons.png: full red heart at u=52,v=0, 9x9. */
    private static final int HEART_U = 52;
    private static final int HEART_V = 0;
    private static final int HEART_SIZE = 9;
    /** Vertical spacing between stacked "+N" popups. */
    private static final int POPUP_SPACING = 11;

    private LifestealHud() {
    }

    /**
     * Draws the overlay, if there is anything to draw.
     *
     * @param graphics     the gui draw context of the current loader's HUD hook
     * @param screenWidth  gui-scaled screen width
     * @param screenHeight gui-scaled screen height
     * @param settings     the current configuration snapshot
     */
    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight, LifestealSettings settings) {
        Deque<HealPopups.HealEvent> active = HealPopups.active();
        LifestealSettings.Visual visual = settings.visual();

        if (!visual.overlayEnabled()) {
            if (!active.isEmpty()) {
                HealPopups.clear();
            }
            return;
        }
        if (active.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        // The HUD overlay layer is also drawn behind open screens (inventory,
        // chat, pause menu, death screen). Skip drawing there so the popup never
        // floats on top of a GUI. Events are left alone: they expire on their
        // own and the queue is capped, so nothing leaks.
        if (mc.screen != null || mc.options.hideGui) {
            return;
        }

        // Config durations are in ticks (20 = 1s). Age in wall-clock millis so
        // the popup lasts the same real time at any frame rate or tick rate.
        long now = System.currentTimeMillis();
        long popupDurationMs = visual.popupDurationTicks() * 50L;
        long bounceDurationMs = visual.heartBounceDurationTicks() * 50L;
        // Keep an event around until both of its animations are done, otherwise a
        // bounce configured longer than the popup would be cut short.
        long keepDurationMs = Math.max(popupDurationMs, bounceDurationMs);

        // The vanilla health bar sits above the hotbar. Its right edge is at
        // screenWidth/2 + 91 (the hotbar right edge). We place our overlay just
        // above the topmost heart row, on the right end — the "top-right corner
        // of the health indicator".
        int rightEdge = screenWidth / 2 + 91;
        int topY = screenHeight - 39 - 10; // above first heart row
        // Keep the label on screen when the window is narrow (high GUI scale on a
        // small window would otherwise push "+N" past the right edge and clip it).
        int textX = Math.min(rightEdge + 4, screenWidth - HEART_SIZE - 2);

        int baseColor = visual.popupColor();
        double risePixels = visual.popupRisePixels();

        // Single pass: evict finished events, draw the live popups, and remember
        // the newest one (added last) for the heart bounce.
        HealPopups.HealEvent newest = null;
        int row = 0;
        Iterator<HealPopups.HealEvent> it = active.iterator();
        while (it.hasNext()) {
            HealPopups.HealEvent ev = it.next();
            long age = ev.ageMillis(now);

            if (age > keepDurationMs) {
                it.remove();
                continue;
            }
            newest = ev;

            if (age > popupDurationMs) {
                continue; // popup faded out, but its bounce may still be running
            }

            float progress = popupDurationMs <= 0L ? 1.0F
                    : Mth.clamp((float) age / popupDurationMs, 0.0F, 1.0F);
            int alpha = (int) (255.0F * (1.0F - progress));
            if (alpha <= 0) {
                continue;
            }
            int drawColor = (alpha << 24) | (baseColor & 0x00FFFFFF);

            int y = (int) (topY - risePixels * progress) - row * POPUP_SPACING;
            graphics.drawString(mc.font, ev.label, textX, y, drawColor, true);
            row++;
        }

        if (newest == null || !visual.heartBounceEnabled()) {
            return;
        }

        long newestAge = newest.ageMillis(now);
        if (newestAge > bounceDurationMs) {
            return;
        }

        // Bounce: sine arc — quick up, gentle down. Amplitude 3px.
        float bounceProgress = bounceDurationMs <= 0L ? 1.0F
                : (float) newestAge / bounceDurationMs;
        float bounce = (float) Math.sin(bounceProgress * Math.PI) * 3.0F;

        // Heart icon: blit the 9x9 full-heart slice from vanilla icons.png.
        // GuiGraphics manages texture binding/blend for us.
        graphics.blit(ICONS, textX, (int) (topY - 14 - bounce), HEART_U, HEART_V, HEART_SIZE, HEART_SIZE);
    }
}
