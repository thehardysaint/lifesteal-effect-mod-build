package com.hardysaint.lifesteal.network;

import com.hardysaint.lifesteal.client.HealPopups;
import com.hardysaint.lifesteal.config.LifestealConfig;

/**
 * Dist-safe bridge from the packet handler to the client-side popup queue.
 *
 * <p>This class is only ever referenced from inside a
 * {@code FMLEnvironment.dist == Dist.CLIENT} guard, so it is never
 * class-loaded on a dedicated server. That keeps {@link HealPopups}
 * (which transitively references {@code Minecraft} and other client-only
 * classes) off the server's classpath at runtime.</p>
 */
final class ClientProxy {
    private ClientProxy() {
    }

    static void onLifestealHeal(float healAmount) {
        HealPopups.push(healAmount, LifestealConfig.settings().visual().popupShowDecimal());
    }
}
