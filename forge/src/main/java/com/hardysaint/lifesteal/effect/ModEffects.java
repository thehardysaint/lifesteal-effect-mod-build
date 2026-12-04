package com.hardysaint.lifesteal.effect;

import com.hardysaint.lifesteal.LifestealMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registers the Lifesteal Effect's custom status effect (Forge). */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, LifestealMod.MOD_ID);

    public static final RegistryObject<MobEffect> LIFESTEAL =
            EFFECTS.register("lifesteal", LifestealEffect::new);

    private ModEffects() {
    }

    public static void register(IEventBus modEventBus) {
        EFFECTS.register(modEventBus);
    }
}
