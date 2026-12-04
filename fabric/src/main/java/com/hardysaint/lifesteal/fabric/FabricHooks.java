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
 * <p>The mixin measures the health a living entity actually lost across
 * {@code LivingEntity#actuallyHurt} — the same point at which Forge fires
 * {@code LivingDamageEvent} (after armor, enchantment and absorption mitigation,
 * immediately before the final {@code setHealth}). That makes this the closest
 * Fabric equivalent of the Forge hook, so the three builds share one set of
 * rules.</p>
 *
 * <p>One documented deviation: on a lethal hit the target's health floors at
 * zero, so the "damage" seen here is clamped to its remaining health. With the
 * default {@code FLAT} heal mode this makes no difference at all; it only shows
 * up when {@code healPercentageOfDamage} is enabled and the hit overkills.</p>
 */
public final class FabricHooks {

    private FabricHooks() {
    }

    /** Called from the mixin for every living entity that actually lost health to a hit. */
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
