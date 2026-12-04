package com.hardysaint.lifesteal.fabric;

import com.hardysaint.lifesteal.LifestealSettings;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fabric server → client notification that a lifesteal heal happened.
 *
 * <p>Uses the same channel name and payload as the Forge/NeoForge build
 * ({@code lifesteal:heal}, a single float of HP healed) but travels as a Fabric
 * custom payload instead of going through a {@code SimpleChannel}. The client
 * receiver is registered in {@link LifestealFabricClient}.</p>
 */
public final class FabricNetwork {

    /** Channel carrying one float: the HP actually restored. */
    public static final ResourceLocation HEAL_CHANNEL = new ResourceLocation(LifestealFabric.MOD_ID, "heal");

    /** How far (in blocks) other players see a lifesteal popup when {@code onlySelf} is false. */
    private static final double BROADCAST_RADIUS = 32.0;

    private FabricNetwork() {
    }

    public static void sendHeal(ServerPlayer attacker, float healAmount, LifestealSettings.Visual visual) {
        if (visual.onlySelf() || attacker.server == null) {
            send(attacker, healAmount);
            return;
        }

        double radiusSq = BROADCAST_RADIUS * BROADCAST_RADIUS;
        for (ServerPlayer viewer : attacker.server.getPlayerList().getPlayers()) {
            if (viewer != attacker
                    && (viewer.level() != attacker.level() || viewer.distanceToSqr(attacker) > radiusSq)) {
                continue;
            }
            send(viewer, healAmount);
        }
    }

    private static void send(ServerPlayer player, float healAmount) {
        // A client without the mod cannot receive the payload; skip it instead of
        // spamming the log with "unknown custom packet" warnings.
        if (!ServerPlayNetworking.canSend(player, HEAL_CHANNEL)) {
            return;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeFloat(healAmount);
        ServerPlayNetworking.send(player, HEAL_CHANNEL, buf);
    }
}
