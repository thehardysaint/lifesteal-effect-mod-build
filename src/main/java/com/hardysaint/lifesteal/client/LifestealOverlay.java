package com.hardysaint.lifesteal.client;

import com.hardysaint.lifesteal.config.LifestealConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;

/**
 * Client HUD overlay for the lifesteal heal visual.
 *
 * <p>Renders, in the top-right corner of the player's health-bar row:</p>
 * <ul>
 *   <li>a bouncing heart icon (the same wobble feel natural hunger-regen gives), and</li>
 *   <li>a "+N" HP popup that rises a few pixels and fades out over its lifetime.</li>
 * </ul>
 *
 * <p>This is purely a HUD draw — no potion effect is applied, so the player's
 * inventory never shows a "Regeneration" icon. The actual heal already happened
 * server-side; this just makes it feel good to land.</p>
 *
 * <p>Registered via {@link RegisterGuiOverlaysEvent#registerAboveAll} so the
 * overlay sits on top of the vanilla HUD layers (including the health row).</p>
 */
@Mod.EventBusSubscriber(value = net.minecraftforge.api.distmarker.Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LifestealOverlay {

    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    /** Heart sprite in icons.png: full red heart at u=52,v=0, 9x9. */
    private static final int HEART_U = 52;
    private static final int HEART_V = 0;
    private static final int HEART_SIZE = 9;

    private LifestealOverlay() {
    }

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiOverlaysEvent event) {
        // registerAboveAll places us on top of the vanilla HUD layers (including
        // the health bar), which is what we want so our heart + popup aren't
        // covered by the hotbar row. The id is a plain String on Forge 47.
        event.registerAboveAll("lifesteal_heal",
                (gui, graphics, partialTick, screenWidth, screenHeight) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gui == null) {
            return;
        }
        if (!LifestealConfig.visualOverlayEnabled()) {
            ClientLifestealVisuals.clear();
            return;
        }

        // Config durations are in ticks (20 = 1s). Age in wall-clock millis so
        // the popup lasts the same real time at any frame rate or tick rate.
        long now = System.currentTimeMillis();
        long popupDurationMs = LifestealConfig.visualPopupDurationTicks() * 50L;
        long bounceDurationMs = LifestealConfig.visualHeartBounceDurationTicks() * 50L;

        // Drop expired events.
        Iterator<ClientLifestealVisuals.HealEvent> it = ClientLifestealVisuals.active().iterator();
        while (it.hasNext()) {
            ClientLifestealVisuals.HealEvent ev = it.next();
            if (ev.ageMillis(now) > popupDurationMs) {
                it.remove();
            }
        }

        if (ClientLifestealVisuals.active().isEmpty()) {
            return;
        }

        // The vanilla health bar sits above the hotbar. Its right edge is at
        // screenWidth/2 + 91 (the hotbar right edge). We place our overlay just
        // above the topmost heart row, on the right end — the "top-right corner
        // of the health indicator".
        int rightEdge = mc.getWindow().getGuiScaledWidth() / 2 + 91;
        int topY = mc.getWindow().getGuiScaledHeight() - 39 - 10; // above first heart row

        int color = LifestealConfig.visualPopupColor() | 0xFF000000; // force opaque alpha for the math, fade applied later
        int bounceIndex = 0;
        for (ClientLifestealVisuals.HealEvent ev : ClientLifestealVisuals.active()) {
            float progress = popupDurationMs == 0 ? 1.0F
                    : (float) ev.ageMillis(now) / popupDurationMs; // 0..1
            progress = Mth.clamp(progress, 0.0F, 1.0F);
            int alpha = (int) (255 * (1.0F - progress));
            if (alpha <= 0) {
                bounceIndex++;
                continue;
            }
            int drawColor = (alpha << 24) | (color & 0x00FFFFFF);

            double rise = LifestealConfig.visualPopupRisePixels() * progress;
            int x = rightEdge + 4;
            int y = (int) (topY - rise) - bounceIndex * 11;

            // --- "+N" text ---
            String text = formatHeal(ev.healAmount);
            Component comp = Component.literal(text);
            // shadow + main, in the configured color (red default).
            graphics.drawString(mc.font, comp, x, y, drawColor, true);

            bounceIndex++;
        }

        // --- Bouncing heart (single, driven by the newest event) ---
        ClientLifestealVisuals.HealEvent newest = null;
        for (ClientLifestealVisuals.HealEvent ev : ClientLifestealVisuals.active()) {
            newest = ev;
        }
        if (newest != null && LifestealConfig.visualHeartBounceEnabled()
                && newest.ageMillis(now) <= bounceDurationMs) {
            float bp = bounceDurationMs == 0 ? 1.0F
                    : (float) newest.ageMillis(now) / bounceDurationMs; // 0..1
            // Bounce: sine arc — quick up, gentle down. Amplitude 3px.
            float bounce = (float) Math.sin(bp * Math.PI) * 3.0F;
            int heartX = rightEdge + 4;
            int heartY = (int) (topY - 14 - bounce);

            // Heart icon: blit the 9x9 full-heart slice from vanilla icons.png.
            // GuiGraphics manages texture binding/blend for us.
            graphics.blit(ICONS, heartX, heartY, HEART_U, HEART_V, HEART_SIZE, HEART_SIZE);
        }
    }

    private static String formatHeal(float hp) {
        if (LifestealConfig.visualPopupShowDecimal()) {
            return "+" + String.format(java.util.Locale.ROOT, "%.1f", hp);
        }
        long rounded = Math.round(hp);
        return "+" + rounded;
    }
}
