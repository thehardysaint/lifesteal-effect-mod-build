package com.hardysaint.lifesteal.command;

import com.hardysaint.lifesteal.LifestealSettings;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;

/**
 * The {@code /lifesteal} command, shared by every loader build.
 *
 * <pre>
 * /lifesteal status   — prints the live settings and the sender's effect, for anyone
 * /lifesteal reload   — re-reads the config file, permission level 2 (operators)
 * </pre>
 *
 * <p>The command tree only uses vanilla classes, so the loader builds merely hand
 * it a dispatcher and a {@link Access} implementation. That keeps the output
 * identical across Forge, NeoForge and Fabric.</p>
 */
public final class LifestealCommand {

    /** What a reload attempt did. */
    public enum ReloadResult {
        /** The file was re-read from disk. */
        RELOADED,
        /** The loader watches the file itself, so the values were already current. */
        ALREADY_LIVE,
        /** Reading failed; the previous values are still in use. */
        FAILED
    }

    /** Loader-provided access to the live configuration and the registered effect. */
    public interface Access {
        LifestealSettings settings();

        /** Human-readable config location, e.g. {@code config/lifesteal.json5}. */
        String configLocation();

        ReloadResult reload();

        /** The registered {@code lifesteal:lifesteal} effect instance. */
        MobEffect effect();
    }

    private LifestealCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Access access) {
        dispatcher.register(
                Commands.literal("lifesteal")
                        .then(Commands.literal("status")
                                .executes(context -> status(context.getSource(), access)))
                        .then(Commands.literal("reload")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> reload(context.getSource(), access))));
    }

    private static int status(CommandSourceStack source, Access access) {
        LifestealSettings settings = access.settings();
        LifestealSettings.Healing healing = settings.healing();
        LifestealSettings.Sources sources = settings.sources();
        LifestealSettings.Visual visual = settings.visual();

        source.sendSuccess(() -> Component.translatable("lifesteal.command.status.title")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

        row(source, "enabled", String.valueOf(settings.enabled()));
        row(source, "healMode", healing.mode().name());
        row(source, "healBaseAmount", num(healing.baseAmount()));
        row(source, "healPerAmplifier", num(healing.perAmplifier()));
        row(source, "healPercentageOfDamage", num(healing.percentageOfDamage()));
        row(source, "maxHealPerHit", num(healing.maxPerHit()));
        row(source, "amplifierCap", Integer.toString(healing.amplifierCap()));
        row(source, "minDamageToTrigger", num(healing.minDamageToTrigger()));
        row(source, "allowProjectile", String.valueOf(sources.allowProjectile()));
        row(source, "allowIndirect", String.valueOf(sources.allowIndirect()));
        row(source, "blacklistBosses", String.valueOf(sources.blacklistBosses()));
        row(source, "blacklistPlayers", String.valueOf(sources.blacklistPlayers()));
        row(source, "respectMaxHealth", String.valueOf(settings.limits().respectMaxHealth()));
        row(source, "overlayEnabled", String.valueOf(visual.overlayEnabled()));
        row(source, "onlySelf", String.valueOf(visual.onlySelf()));
        row(source, "config", access.configLocation());

        Entity entity = source.getEntity();
        if (entity instanceof LivingEntity living) {
            MobEffectInstance instance = living.getEffect(access.effect());
            if (instance == null) {
                source.sendSuccess(() -> Component.translatable("lifesteal.command.status.no_effect")
                        .withStyle(ChatFormatting.GRAY), false);
            } else {
                Component effectName = Component.translatable("lifesteal.command.status.effect",
                        Component.translatable("lifesteal.command.status.effect_value",
                                instance.getEffect().getDisplayName(),
                                instance.getAmplifier() + 1,
                                instance.getDuration() == -1
                                        ? Component.translatable("lifesteal.command.status.infinite")
                                        : Component.literal(instance.getDuration() / 20 + "s")));
                source.sendSuccess(() -> effectName.copy().withStyle(ChatFormatting.GRAY), false);
            }
        }

        return 1;
    }

    private static int reload(CommandSourceStack source, Access access) {
        ReloadResult result = access.reload();
        String location = access.configLocation();

        Component message = switch (result) {
            case RELOADED -> Component.translatable("lifesteal.command.reload.reloaded", location);
            case ALREADY_LIVE -> Component.translatable("lifesteal.command.reload.live", location);
            case FAILED -> Component.translatable("lifesteal.command.reload.failed", location);
        };
        ChatFormatting colour = result == ReloadResult.FAILED ? ChatFormatting.RED : ChatFormatting.GREEN;
        source.sendSuccess(() -> message.copy().withStyle(colour), true);

        // Show the values that are now in effect, so a reload can be verified at a glance.
        if (result != ReloadResult.FAILED) {
            LifestealSettings settings = access.settings();
            row(source, "enabled", String.valueOf(settings.enabled()));
            row(source, "healMode", settings.healing().mode().name());
            row(source, "healBaseAmount", num(settings.healing().baseAmount()));
            row(source, "healPerAmplifier", num(settings.healing().perAmplifier()));
            row(source, "overlayEnabled", String.valueOf(settings.visual().overlayEnabled()));
        }

        return result == ReloadResult.FAILED ? 0 : 1;
    }

    private static void row(CommandSourceStack source, String key, String value) {
        source.sendSuccess(() -> Component.literal("  " + key + ": ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(value).withStyle(ChatFormatting.WHITE)), false);
    }

    private static String num(double value) {
        // Trim trailing zeros so 0.5 stays "0.5" and 1.0 becomes "1".
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        if (formatted.contains(".")) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatted;
    }
}
