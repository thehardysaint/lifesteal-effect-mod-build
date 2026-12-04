package com.hardysaint.lifesteal.fabric;

import com.hardysaint.lifesteal.effect.LifestealEffect;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

/**
 * Fabric entry point for Lifesteal Effect.
 *
 * <p>Registers the {@code lifesteal:lifesteal} status effect, loads the JSON5
 * config and registers the {@code /lifesteal} command. The damage hook lives in a mixin
 * ({@code com.hardysaint.lifesteal.fabric.mixin.LivingEntityMixin}) because
 * Fabric API 1.20.1 has no "after damage" event; the HUD and the network
 * receiver are registered client-side in {@link LifestealFabricClient}.</p>
 */
public final class LifestealFabric implements ModInitializer {

    public static final String MOD_ID = "lifesteal";
    public static final ResourceLocation EFFECT_ID = new ResourceLocation(MOD_ID, "lifesteal");

    private static MobEffect effect;

    /** The registered effect instance, used for the attacker's effect lookup. */
    public static MobEffect effect() {
        return effect;
    }

    @Override
    public void onInitialize() {
        effect = Registry.register(BuiltInRegistries.MOB_EFFECT, EFFECT_ID, new LifestealEffect());
        FabricConfig.load();
        FabricCommands.register();
    }
}
