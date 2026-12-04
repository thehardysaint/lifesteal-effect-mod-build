package com.hardysaint.lifesteal.fabric.mixin;

import com.hardysaint.lifesteal.fabric.FabricHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric damage hook for Lifesteal Effect.
 *
 * <p>Fabric API 1.20.1 exposes no "after damage" event, so we inject at the head
 * of {@code actuallyHurt} — the point where the final, already-mitigated damage
 * amount is applied. {@code FabricHooks} then runs the same shared heal logic
 * that the Forge/NeoForge builds run from {@code LivingDamageEvent}.</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void lifesteal$onActuallyHurt(DamageSource source, float amount, CallbackInfo ci) {
        FabricHooks.onLivingDamage((LivingEntity) (Object) this, source, amount);
    }
}
