package com.hardysaint.lifesteal.fabric;

import com.hardysaint.lifesteal.LifestealHealer;
import com.hardysaint.lifesteal.LifestealSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Bridge called by the {@code LivingEntity} mixin.
 *
 * <p>The mixin fires at the head of {@code LivingEntity#actuallyHurt}, i.e. once
 * the hit has passed every vanilla immunity/armor/absorption check and the final
 * amount is about to be subtracted. That is the closest Fabric equivalent of
 * Forge's {@code LivingDamageEvent} at {@code EventPriority.LOWEST}, so the three
 * builds share one set of rules.</p>
 */
public final class FabricHooks {

    private FabricHooks() {
    }

    /** Called from the mixin for every living entity that is about to take damage. */
    public static void onLivingDamage(LivingEntity target, DamageSource source, float amount) {
        // Cheap early outs, in order of cost: server side, player attacker, then config.
        if (!(target.level() instanceof ServerLevel)) {
            return;
        }
        if (!(source.getEntity() instanceof Player attacker)) {
            return;
        }

        LifestealSettings settings = FabricConfig.settings();
        float healed = LifestealHealer.handle(attacker, target, source, amount, LifestealFabric.effect(), settings);
        if (healed <= 0.0F) {
            return;
        }

        // Two independent gates: the server only sends when overlayEnabled is
        // true (admin master switch), and each client re-checks its own value
        // before drawing (player choice).
        if (settings.visual().overlayEnabled() && attacker instanceof ServerPlayer serverPlayer) {
            FabricNetwork.sendHeal(serverPlayer, healed, settings.visual());
        }
    }
}
