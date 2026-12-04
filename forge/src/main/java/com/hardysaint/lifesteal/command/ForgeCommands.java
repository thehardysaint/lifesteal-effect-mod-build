package com.hardysaint.lifesteal.command;

import com.hardysaint.lifesteal.LifestealMod;
import com.hardysaint.lifesteal.LifestealSettings;
import com.hardysaint.lifesteal.config.LifestealConfig;
import com.hardysaint.lifesteal.effect.ModEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Registers {@code /lifesteal} on Forge and NeoForge 1.20.1.
 *
 * <p>Forge watches {@code config/lifesteal-common.toml} and reloads it when the
 * file changes, so {@code /lifesteal reload} only has to report the values that
 * are already live; it never has to re-parse anything itself.</p>
 */
@Mod.EventBusSubscriber(modid = LifestealMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeCommands {

    private static final LifestealCommand.Access ACCESS = new LifestealCommand.Access() {
        @Override
        public LifestealSettings settings() {
            return LifestealConfig.settings();
        }

        @Override
        public String configLocation() {
            return LifestealConfig.CONFIG_LOCATION;
        }

        @Override
        public LifestealCommand.ReloadResult reload() {
            // Forge's config watcher has already applied any file change, so there is
            // nothing to re-parse: report whether the values are readable right now.
            return LifestealConfig.isLoaded()
                    ? LifestealCommand.ReloadResult.ALREADY_LIVE
                    : LifestealCommand.ReloadResult.FAILED;
        }

        @Override
        public MobEffect effect() {
            return ModEffects.LIFESTEAL.get();
        }
    };

    private ForgeCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LifestealCommand.register(event.getDispatcher(), ACCESS);
    }
}
