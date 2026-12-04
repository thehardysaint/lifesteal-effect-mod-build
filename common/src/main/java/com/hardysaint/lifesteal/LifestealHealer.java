package com.hardysaint.lifesteal;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

/**
 * The entire Lifesteal Effect gameplay implementation, written against plain
 * Minecraft classes only.
 *
 * <p>Every loader funnels its "a living entity just took damage" hook here, so
 * Forge, NeoForge and Fabric run byte-for-byte the same rules: which sources may
 * trigger, which targets are filtered out, how the amplifier maps onto HP, how
 * the per-hit cap and the max-health clamp apply, and what the HUD popup shows.</p>
 *
 * <p>Loader notes: Forge/NeoForge call this from {@code LivingDamageEvent} at
 * priority {@code LOWEST}, i.e. after other mods had their chance to cancel or
 * adjust the hit. Fabric calls it from a mixin at the head of
 * {@code LivingEntity#actuallyHurt}, which is the point where the final,
 * already-mitigated amount is about to be subtracted.</p>
 */
public final class LifestealHealer {

    private LifestealHealer() {
    }

    /**
     * Applies lifesteal for one damage event.
     *
     * @param attacker the player credited with the damage (may be the shooter of a projectile)
     * @param target   the entity that is taking the damage
     * @param source   the damage source, used for the source-type filters
     * @param damage   the final post-armor/post-absorption damage amount
     * @param effect   the registered {@code lifesteal:lifesteal} effect instance
     * @param settings the current configuration snapshot
     * @return the HP actually restored (0 when nothing was healed)
     */
    public static float handle(LivingEntity attacker,
                               LivingEntity target,
                               DamageSource source,
                               float damage,
                               MobEffect effect,
                               LifestealSettings settings) {
        if (damage <= 0.0F || target == null || attacker == null || attacker == target) {
            return 0.0F;
        }
        if (!settings.enabled()) {
            return 0.0F;
        }
        if (damage < settings.healing().minDamageToTrigger()) {
            return 0.0F;
        }
        if (!(attacker instanceof Player)) {
            return 0.0F;
        }
        // Server side only: the client receives the resulting health sync, and a
        // client-side heal would desync the HUD against the server's value.
        if (attacker.level().isClientSide || !attacker.isAlive()) {
            return 0.0F;
        }

        MobEffectInstance lifesteal = attacker.getEffect(effect);
        if (lifesteal == null) {
            return 0.0F;
        }

        if (!sourceAllowed(source, settings.sources())) {
            return 0.0F;
        }
        if (!targetAllowed(target, settings.sources())) {
            return 0.0F;
        }

        int amplifier = Math.max(0, Math.min(settings.healing().amplifierCap(), lifesteal.getAmplifier()));
        double heal = computeHeal(amplifier, damage, settings.healing());

        // Optional per-hit hard cap.
        double maxPerHit = settings.healing().maxPerHit();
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
        if (settings.limits().respectMaxHealth()) {
            float missing = attacker.getMaxHealth() - attacker.getHealth();
            if (missing <= 0.0F) {
                return 0.0F;
            }
            if (heal > missing) {
                heal = missing;
            }
        }

        if (heal <= 0.0) {
            return 0.0F;
        }

        // Capture the health before healing so the HUD popup can report the amount
        // actually restored: Entity.heal() always clamps to max health, so a heal
        // larger than the missing health would otherwise show an inflated number.
        float healthBefore = attacker.getHealth();
        attacker.heal((float) heal);
        float healed = attacker.getHealth() - healthBefore;
        return Math.max(0.0F, healed);
    }

    /**
     * Classifies the damage source. Melee always passes; projectiles and other
     * indirect sources are gated by their own toggles.
     */
    private static boolean sourceAllowed(DamageSource source, LifestealSettings.Sources sources) {
        if (source.is(DamageTypes.PLAYER_ATTACK)) {
            return true; // the core use case, never gated
        }
        boolean isProjectile = source.is(DamageTypes.ARROW)
                || source.is(DamageTypes.TRIDENT)
                || source.is(DamageTypes.MOB_PROJECTILE)
                || source.is(DamageTypes.THROWN)
                || source.is(DamageTypes.FIREBALL);
        if (isProjectile) {
            return sources.allowProjectile();
        }
        // Anything else the player is credited for (thorns, TNT, fire spread, ...).
        return sources.allowIndirect();
    }

    /** Target-side filters: self damage, PvP and vanilla bosses. */
    private static boolean targetAllowed(LivingEntity target, LifestealSettings.Sources sources) {
        if (sources.blacklistPlayers() && target instanceof Player) {
            return false;
        }
        if (sources.blacklistBosses() && isBoss(target)) {
            return false;
        }
        return true;
    }

    /**
     * Vanilla boss classification used by the {@code blacklistBosses} option.
     * Uses instanceof rather than entity-type tags so it works without datapack edits.
     */
    public static boolean isBoss(LivingEntity entity) {
        return entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof ElderGuardian
                || entity instanceof Warden;
    }

    /** Maps the (amplifier, damage) pair onto a heal amount per the configured mode. */
    public static double computeHeal(int amplifier, float damage, LifestealSettings.Healing healing) {
        double base;
        if (healing.mode() == LifestealSettings.HealMode.LINEAR) {
            base = healing.baseAmount() + amplifier * healing.perAmplifier();
        } else {
            // FLAT: original 1.0.0 behaviour. Amplifier 0 heals the configured base;
            // any amplifier > 0 heals that amplifier value (clamped) for backward compat.
            base = amplifier == 0 ? healing.baseAmount() : (double) amplifier;
        }

        double pct = healing.percentageOfDamage();
        if (pct > 0.0) {
            base += pct * damage;
        }
        return base;
    }
}
