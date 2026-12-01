package com.hardysaint.lifesteal.network;

import com.hardysaint.lifesteal.client.ClientLifestealVisuals;

/**
 * Dist-safe bridge to the client-side visuals.
 *
 * <p>This class is only ever referenced from inside a
 * {@code FMLEnvironment.dist == Dist.CLIENT} guard, so it is never
 * class-loaded on a dedicated server. That keeps {@code ClientLifestealVisuals}
 * (which transitively references {@code Minecraft} and other client-only
 * classes) off the server's classpath at runtime.</p>
 */
final class ClientProxy {
    private ClientProxy() {
    }

    static void onLifestealHeal(float healAmount) {
        ClientLifestealVisuals.onLifestealHeal(healAmount);
    }
}
