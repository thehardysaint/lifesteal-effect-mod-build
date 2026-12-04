package com.hardysaint.lifesteal;

import com.hardysaint.lifesteal.config.LifestealConfig;
import com.hardysaint.lifesteal.effect.ModEffects;
import com.hardysaint.lifesteal.network.ModMessages;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Main entry point for the Forge build of Lifesteal Effect.
 *
 * <p>Registers the custom mob effect on the mod event bus, registers the Forge
 * config spec, and registers the network channel used to tell the client when a
 * lifesteal heal happened (so the HUD overlay can fire).</p>
 *
 * <p>The gameplay itself lives in {@code common} and is shared with the Fabric
 * and NeoForge builds — see {@link LifestealHealer}.</p>
 */
@Mod(LifestealMod.MOD_ID)
public final class LifestealMod {
    public static final String MOD_ID = "lifesteal";

    public LifestealMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEffects.register(modEventBus);

        // Register the network channel. Done at construction so it is ready
        // before any LivingDamageEvent can fire.
        ModMessages.register();

        // Register the Forge config. The file config/lifesteal-common.toml is
        // written on first launch with the spec defaults.
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, LifestealConfig.SPEC, "lifesteal-common.toml");
    }
}
