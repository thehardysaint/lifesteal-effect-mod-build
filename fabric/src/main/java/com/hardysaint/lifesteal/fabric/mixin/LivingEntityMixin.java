package com.hardysaint.lifesteal.fabric.mixin;

import com.hardysaint.lifesteal.fabric.FabricHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric damage hook for Lifesteal Effect.
 *
 * <p>Fabric API 1.20.1 exposes no "after damage" event, so this mixin measures
 * the damage that was really applied around {@code LivingEntity#actuallyHurt}.</p>
 *
 * <p>Why both ends of the method: in 1.20.1 armor, enchantment and absorption
 * mitigation all happen <em>inside</em> {@code actuallyHurt}, and Forge fires
 * {@code LivingDamageEvent} right before the final {@code setHealth} call.
 * Reading the method argument at {@code HEAD} would therefore see the raw,
 * pre-armor number. Capturing health at {@code HEAD} and comparing it at
 * {@code RETURN} yields exactly the amount Forge reports (post-armor,
 * post-absorption), without depending on fragile bytecode offsets. The only
 * difference is a lethal hit, where the target's health floors at zero — see the
 * README compatibility notes.</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Unique
    private float lifesteal$healthBeforeHit;

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void lifesteal$captureHealth(DamageSource source, float amount, CallbackInfo ci) {
        lifesteal$healthBeforeHit = ((LivingEntity) (Object) this).getHealth();
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void lifesteal$afterHurt(DamageSource source, float amount, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        float dealt = lifesteal$healthBeforeHit - self.getHealth();
        if (dealt <= 0.0F) {
            // Fully blocked, absorbed or voided damage: nothing landed, no lifesteal.
            return;
        }
        FabricHooks.onLivingDamage(self, source, dealt);
    }
}
