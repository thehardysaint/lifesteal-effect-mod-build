package com.hardysaint.lifesteal.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> client notification that a lifesteal heal just happened to this
 * player. Carries the heal amount (in HP) so the HUD overlay can show a
 * bouncing heart and a "+N" popup. No gameplay state changes here — the
 * actual heal already happened server-side before this packet was sent.
 */
public record LifestealHealPacket(float healAmount) {

    public static void encode(LifestealHealPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.healAmount);
    }

    public static LifestealHealPacket decode(FriendlyByteBuf buf) {
        return new LifestealHealPacket(buf.readFloat());
    }

    public static void handle(LifestealHealPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            // Only the client ever receives this packet. Guard the client-class
            // reference with a dist check so a dedicated server never tries to
            // load ClientLifestealVisuals (which references Minecraft/client classes).
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientProxy.onLifestealHeal(msg.healAmount);
            }
        });
        context.setPacketHandled(true);
    }
}

