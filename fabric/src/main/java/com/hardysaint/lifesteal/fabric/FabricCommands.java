package com.hardysaint.lifesteal.fabric;

import com.hardysaint.lifesteal.LifestealSettings;
import com.hardysaint.lifesteal.command.LifestealCommand;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.world.effect.MobEffect;

/**
 * Wires the shared {@code /lifesteal} command to Fabric's command API.
 *
 * <p>Unlike Forge, Fabric never re-reads the config on its own, so
 * {@code /lifesteal reload} does the file read here.</p>
 */
public final class FabricCommands {

    private static final LifestealCommand.Access ACCESS = new LifestealCommand.Access() {
        @Override
        public LifestealSettings settings() {
            return FabricConfig.settings();
        }

        @Override
        public String configLocation() {
            return FabricConfig.displayLocation();
        }

        @Override
        public LifestealCommand.ReloadResult reload() {
            FabricConfig.load();
            return FabricConfig.lastLoadSucceeded()
                    ? LifestealCommand.ReloadResult.RELOADED
                    : LifestealCommand.ReloadResult.FAILED;
        }

        @Override
        public MobEffect effect() {
            return LifestealFabric.effect();
        }
    };

    private FabricCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                LifestealCommand.register(dispatcher, ACCESS));
    }
}
