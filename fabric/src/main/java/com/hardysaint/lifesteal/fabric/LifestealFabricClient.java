package com.hardysaint.lifesteal.fabric;

import com.hardysaint.lifesteal.client.HealPopups;
import com.hardysaint.lifesteal.client.LifestealHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;

/**
 * Fabric client entry point: receives the heal payload and draws the shared HUD
 * overlay through Fabric's {@link HudRenderCallback}.
 */
public final class LifestealFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(FabricNetwork.HEAL_CHANNEL,
                (client, handler, buf, responseSender) -> {
                    float healAmount = buf.readFloat();
                    // Network callbacks run off the render thread; hop onto it before
                    // touching the popup queue.
                    client.execute(() -> HealPopups.push(
                            healAmount, FabricConfig.settings().visual().popupShowDecimal()));
                });

        HudRenderCallback.EVENT.register((graphics, tickDelta) -> {
            Minecraft mc = Minecraft.getInstance();
            LifestealHud.render(
                    graphics,
                    mc.getWindow().getGuiScaledWidth(),
                    mc.getWindow().getGuiScaledHeight(),
                    FabricConfig.settings());
        });
    }
}
