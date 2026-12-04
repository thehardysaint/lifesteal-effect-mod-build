package com.hardysaint.lifesteal.client;

import com.hardysaint.lifesteal.LifestealMod;
import com.hardysaint.lifesteal.config.LifestealConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Registers the shared lifesteal HUD overlay with Forge's overlay system
 * (this class is also used by the NeoForge 1.20.1 build, whose client API is
 * identical).
 *
 * <p>Registered via {@link RegisterGuiOverlaysEvent#registerAboveAll} so the
 * overlay sits on top of the vanilla HUD layers (including the health row).
 * The drawing itself lives in {@link LifestealHud}, shared by all loaders.</p>
 */
@Mod.EventBusSubscriber(modid = LifestealMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LifestealOverlay {

    private LifestealOverlay() {
    }

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("lifesteal_heal",
                (gui, graphics, partialTick, screenWidth, screenHeight) ->
                        LifestealHud.render(graphics, screenWidth, screenHeight, LifestealConfig.settings()));
    }
}
