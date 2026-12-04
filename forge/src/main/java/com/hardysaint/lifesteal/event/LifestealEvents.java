package com.hardysaint.lifesteal.event;

import com.hardysaint.lifesteal.LifestealHealer;
import com.hardysaint.lifesteal.LifestealMod;
import com.hardysaint.lifesteal.LifestealSettings;
import com.hardysaint.lifesteal.config.LifestealConfig;
import com.hardysaint.lifesteal.effect.ModEffects;
import com.hardysaint.lifesteal.network.ModMessages;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge glue between {@link LivingDamageEvent} and the shared {@link LifestealHealer}.
 *
 * <p>Subscribes at {@link EventPriority#LOWEST} so every other listener
 * (protection, damage-cap, immunity settings, and mods that cancel the hit) has
 * already run. Only then is the heal computed, from the final post-armor,
 * post-potion, post-absorption amount — so a hit that another mod cancels never
 * heals, and percentage healing is based on damage that is really about to
 * land.</p>
 */
@Mod.EventBusSubscriber(modid = LifestealMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LifestealEvents {
    private LifestealEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled()) {
            return;
        }
        Entity causingEntity = event.getSource().getEntity();
        if (!(causingEntity instanceof Player attacker)) {
            return;
        }
        LivingEntity target = event.getEntity();

        LifestealSettings settings = LifestealConfig.settings();
        float healed = LifestealHealer.handle(
                attacker, target, event.getSource(), event.getAmount(), ModEffects.LIFESTEAL.get(), settings);
        if (healed <= 0.0F) {
            return;
        }

        // --- Visual feedback (HUD overlay only — no potion effect) ---------------
        // Two independent gates: the server only sends when overlayEnabled is
        // true (so a server admin can switch the effect off for everyone), and
        // each client also checks its own overlayEnabled value before drawing,
        // so a player can turn popups off locally. Both default to true.
        if (settings.visual().overlayEnabled() && attacker instanceof ServerPlayer serverPlayer) {
            ModMessages.sendHealTo(serverPlayer, healed, settings.visual());
        }
    }
}
