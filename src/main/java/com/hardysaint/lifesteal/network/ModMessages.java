package com.hardysaint.lifesteal.network;

import com.hardysaint.lifesteal.LifestealMod;
import com.hardysaint.lifesteal.config.LifestealConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Network channel for the Lifesteal Effect mod.
 *
 * <p>The lifesteal heal runs on the logical server, but the HUD overlay
 * (bouncing heart + "+N" popup) is a client-side render. When the server
 * decides a lifesteal heal happened, it sends a {@link LifestealHealPacket}
 * to the attacking player's client (and, with {@code onlySelf = false}, to
 * nearby players too) so the overlay can fire. No potion effects are involved
 * — the visual is purely a HUD draw.</p>
 *
 * <p>This class is loaded on both sides. It must NOT reference any
 * client-only class directly; the packet's {@code handle} dispatches to the
 * client visuals only after a {@code FMLEnvironment.dist == Dist.CLIENT}
 * check, so the server never touches client code paths.</p>
 */
public final class ModMessages {
    private static final String PROTOCOL_VERSION = "1";

    /** How far (in blocks) other players see a lifesteal popup when {@code onlySelf} is false. */
    private static final double BROADCAST_RADIUS = 32.0;

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LifestealMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private ModMessages() {
    }

    public static void register() {
        int id = 0;
        INSTANCE.registerMessage(id++, LifestealHealPacket.class,
                LifestealHealPacket::encode,
                LifestealHealPacket::decode,
                LifestealHealPacket::handle);
    }

    /**
     * Notifies the clients that should show a lifesteal heal.
     *
     * <p>With {@code onlySelf} (default) the packet goes to the attacker only.
     * With it disabled the attacker plus any player within {@value #BROADCAST_RADIUS}
     * blocks in the same dimension receives it, so their own HUD shows the popup.</p>
     */
    public static void sendHealTo(ServerPlayer attacker, float healAmount) {
        if (LifestealConfig.visualOnlySelf() || attacker.server == null) {
            INSTANCE.send(PacketDistributor.PLAYER.with(() -> attacker), new LifestealHealPacket(healAmount));
            return;
        }

        double radiusSq = BROADCAST_RADIUS * BROADCAST_RADIUS;
        for (ServerPlayer viewer : attacker.server.getPlayerList().getPlayers()) {
            if (viewer != attacker
                    && (viewer.level() != attacker.level() || viewer.distanceToSqr(attacker) > radiusSq)) {
                continue;
            }
            INSTANCE.send(PacketDistributor.PLAYER.with(() -> viewer), new LifestealHealPacket(healAmount));
        }
    }
}
