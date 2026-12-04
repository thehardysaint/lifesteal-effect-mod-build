package com.hardysaint.lifesteal.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Marker effect. The healing mechanic is handled entirely by the server-side
 * damage hook of whichever loader is running, which funnels into
 * {@link com.hardysaint.lifesteal.LifestealHealer}. This class only selects the
 * visual category and tint colour.
 */
public final class LifestealEffect extends MobEffect {
    public LifestealEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC62845);
    }
}
