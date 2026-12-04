package com.hardysaint.lifesteal.event;

import com.hardysaint.lifesteal.LifestealMod;
import com.hardysaint.lifesteal.config.LifestealConfig;
import com.hardysaint.lifesteal.effect.ModEffects;
import com.hardysaint.lifesteal.network.ModMessages;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side handler for Lifesteal Effect healing.
 *
 * <p>Subscribes to {@link LivingDamageEvent} at {@link EventPriority#LOWEST} so
 * every other listener (protection, damage-cap, immunity, and mods that cancel
 * the hit) has already run. Only then is the heal computed, from the final
 * post-armor, post-potion, post-absorption amount — so a hit that another mod
 * cancels never heals, and percentage healing is based on damage that is
 * really about to land.</p>
 */
@Mod.EventBusSubscriber(modid = LifestealMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LifestealEvents {
    private LifestealEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.0F) {
            return;
        }

        if (!LifestealConfig.enabled()) {
            return;
        }

        float damage = event.getAmount();
        if (damage < LifestealConfig.minDamageToTrigger()) {
            return;
        }

        DamageSource source = event.getSource();

        // getEntity() on the DamageSource is the causing entity. For player-fired
        // projectiles this is the player who fired; for melee it is the player.
        Entity causingEntity = source.getEntity();
        if (!(causingEntity instanceof Player attacker)) {
            return;
        }

        // Run only on the logical server; the client receives the resulting health sync.
        if (attacker.level().isClientSide || !attacker.isAlive()) {
            return;
        }

        MobEffectInstance lifesteal = attacker.getEffect(ModEffects.LIFESTEAL.get());
        if (lifesteal == null) {
            return;
        }

        int amplifier = Math.max(0, Math.min(LifestealConfig.amplifierCap(), lifesteal.getAmplifier()));

        // --- Source filtering -----------------------------------------------------
        // DamageTypes.PLAYER_ATTACK is the vanilla melee tag. Everything else caused
        // by the player is "indirect" (arrows, tridents, thorns, TNT, etc.). Projectiles
        // are a subset of indirect.
        boolean isMelee = source.is(DamageTypes.PLAYER_ATTACK);
        boolean isProjectile = source.is(DamageTypes.ARROW)
                || source.is(DamageTypes.TRIDENT)
                || source.is(DamageTypes.MOB_PROJECTILE)
                || source.is(DamageTypes.THROWN)
                || source.is(DamageTypes.FIREBALL);

        if (isMelee) {
            // Melee is always allowed (the core use case). No further source gate.
        } else if (isProjectile) {
            if (!LifestealConfig.allowProjectile()) {
                return;
            }
        } else {
            // Any other indirect source (thorns, fire_tick caused by player, etc.).
            if (!LifestealConfig.allowIndirect()) {
                return;
            }
        }

        // --- Target filtering -----------------------------------------------------
        LivingEntity target = event.getEntity();
        if (target == attacker) {
            // Self-inflicted damage never lifesteals, even from modded sources.
            return;
        }
        if (LifestealConfig.blacklistPlayers() && target instanceof Player) {
            return;
        }
        if (LifestealConfig.blacklistBosses() && isBoss(target)) {
            return;
        }

        // --- Compute heal ---------------------------------------------------------
        double heal = computeHeal(amplifier, damage);

        // Optional per-hit hard cap.
        double maxPerHit = LifestealConfig.maxHealPerHit();
        if (maxPerHit > 0.0 && heal > maxPerHit) {
            heal = maxPerHit;
        }

        // Config ranges are deliberately generous. A huge (or NaN/Infinity) value
        // would widen to Float.POSITIVE_INFINITY on the cast and make the HUD print
        // "+Infinity", so clamp it to something a body can actually hold.
        if (!Double.isFinite(heal)) {
            heal = attacker.getMaxHealth();
        }

        // Clamp to missing health so we never "overheal".
        if (LifestealConfig.respectMaxHealth()) {
            float missing = attacker.getMaxHealth() - attacker.getHealth();
            if (missing <= 0.0F) {
                return;
            }
            if (heal > missing) {
                heal = missing;
            }
        }

        if (heal <= 0.0) {
            return;
        }

        // Capture the health before healing so the HUD popup can report the
        // amount actually restored. Player.heal() always clamps to max health,
        // so when respectMaxHealth is false the requested heal can exceed what
        // was really applied — reporting the requested value would show a
        // popup larger than the health gained.
        float healthBefore = attacker.getHealth();
        attacker.heal((float) heal);
        float actualHeal = attacker.getHealth() - healthBefore;
        if (actualHeal <= 0.0F) {
            return;
        }

        // --- Visual feedback (HUD overlay only — no potion effect) ---------------
        // Notify the attacker's client (and, when onlySelf = false, nearby players'
        // clients) so it can render the bouncing-heart + "+N" popup. Nothing is
        // applied as a status effect, so the inventory never shows a
        // "Regeneration" icon. Purely a HUD draw.
        // Two independent gates: the server only sends when overlayEnabled is
        // true (so a server admin can switch the effect off for everyone), and
        // each client also checks its own overlayEnabled value before drawing,
        // so a player can turn popups off locally. Both default to true.
        if (LifestealConfig.visualOverlayEnabled() && attacker instanceof ServerPlayer sp) {
            ModMessages.sendHealTo(sp, actualHeal);
        }
    }

    // (The 1.2.0 Regeneration/Absorption visual was removed in 1.2.1: users
    // wanted the heart-bounce + heal popup as a pure HUD indicator, NOT an
    // actual potion effect showing in the inventory. The overlay is now driven
    // by a server->client packet instead — see network/LifestealHealPacket and
    // client/LifestealOverlay.)

    /**
     * Maps the (amplifier, damage) pair onto a heal amount per the configured mode.
     */
    private static double computeHeal(int amplifier, float damage) {
        double base;
        if (LifestealConfig.healMode() == LifestealConfig.HealMode.LINEAR) {
            base = LifestealConfig.healBaseAmount() + amplifier * LifestealConfig.healPerAmplifier();
        } else {
            // FLAT: original 1.0.0 behaviour. Amplifier 0 heals the configured base;
            // any amplifier > 0 heals that amplifier value (clamped) for backward compat.
            base = amplifier == 0
                    ? LifestealConfig.healBaseAmount()
                    : (double) amplifier;
        }

        double pct = LifestealConfig.healPercentageOfDamage();
        if (pct > 0.0) {
            base += pct * damage;
        }
        return base;
    }

    /**
     * Vanilla boss classification used by the {@code blacklistBosses} option.
     * Uses instanceof rather than entity-type tags so it works without datapack edits.
     */
    private static boolean isBoss(LivingEntity entity) {
        return entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof ElderGuardian
                || entity instanceof Warden;
    }
}
