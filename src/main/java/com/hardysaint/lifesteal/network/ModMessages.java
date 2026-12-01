package com.hardysaint.lifesteal.network;

import com.hardysaint.lifesteal.LifestealMod;
import net.minecraft.network.FriendlyByteBuf;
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
 * to the attacking player's client so the overlay can fire. No potion
 * effects are involved — the visual is purely a HUD draw.</p>
 *
 * <p>This class is loaded on both sides. It must NOT reference any
 * client-only class directly; the packet's {@code handle} dispatches to the
 * client visuals via a method reference captured lazily so the client class
 * is only loaded when the packet actually arrives on a client.</p>
 */
public final class ModMessages {
    private static final String PROTOCOL_VERSION = "1";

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
     * Convenience: send a lifesteal-heal notification to the given player's client.
     */
    public static void sendHealTo(ServerPlayer player, float healAmount) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new LifestealHealPacket(healAmount));
    }
}
