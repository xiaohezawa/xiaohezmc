package bck.xahz.fabricmc.demo.def.command;

import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Registers {@code /xhz} and {@code /xiaohez xhz}.
 *
 * <p>Brigadier literals cannot contain a colon (the colon is not part of an
 * unquoted command token), so {@code /xiaohez:xhz} is not a valid literal
 * command name. The namespaced identifier is represented by
 * {@code /xiaohez xhz} instead; {@code /xhz} is the short form.</p>
 */
public final class XhzCommand {
    private XhzCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(build("xhz"));

            // /xiaohez xhz ... works as the namespaced-looking long form.
            dispatcher.register(CommandManager.literal("xiaohez")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(build("xhz")));
        });
    }

    private static LiteralArgumentBuilder<ServerCommandSource> build(String name) {
        return CommandManager.literal(name)
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("config")
                        .executes(context -> {
                            ServerCommandSource source = context.getSource();
                            source.sendFeedback(
                                    () -> Text.translatable(
                                            "command.xiaohez.config.qi_range.current",
                                            XiaohezConfig.getQiRange()
                                    ),
                                    false
                            );
                            source.sendFeedback(
                                    () -> Text.translatable(
                                            "command.xiaohez.config.qi_effect_interval.current",
                                            XiaohezConfig.getQiEffectIntervalTicks(),
                                            ticksToSeconds(XiaohezConfig.getQiEffectIntervalTicks())
                                    ),
                                    false
                            );
                            source.sendFeedback(
                                    () -> Text.translatable(
                                            "command.xiaohez.config.qi_effect_duration.current",
                                            XiaohezConfig.getQiEffectDurationTicks(),
                                            ticksToSeconds(XiaohezConfig.getQiEffectDurationTicks())
                                    ),
                                    false
                            );
                            return 1;
                        })
                        .then(intSetting(
                                "qi_range",
                                XiaohezConfig.MIN_QI_RANGE,
                                XiaohezConfig.MAX_QI_RANGE,
                                XiaohezConfig::getQiRange,
                                XiaohezConfig::setQiRange,
                                false
                        ))
                        .then(intSetting(
                                "qi_effect_interval",
                                XiaohezConfig.MIN_QI_EFFECT_INTERVAL_TICKS,
                                XiaohezConfig.MAX_QI_EFFECT_INTERVAL_TICKS,
                                XiaohezConfig::getQiEffectIntervalTicks,
                                XiaohezConfig::setQiEffectIntervalTicks,
                                true
                        ))
                        .then(intSetting(
                                "qi_effect_duration",
                                XiaohezConfig.MIN_QI_EFFECT_DURATION_TICKS,
                                XiaohezConfig.MAX_QI_EFFECT_DURATION_TICKS,
                                XiaohezConfig::getQiEffectDurationTicks,
                                XiaohezConfig::setQiEffectDurationTicks,
                                true
                        ))
                );
    }

    private static LiteralArgumentBuilder<ServerCommandSource> intSetting(
            String name,
            int min,
            int max,
            IntSupplier getter,
            IntConsumer setter,
            boolean showSeconds
    ) {
        return CommandManager.literal(name)
                .executes(context -> {
                    int value = getter.getAsInt();
                    context.getSource().sendFeedback(
                            () -> showSeconds
                                    ? Text.translatable(
                                            "command.xiaohez.config." + name + ".current",
                                            value, ticksToSeconds(value))
                                    : Text.translatable(
                                            "command.xiaohez.config." + name + ".current",
                                            value),
                            false
                    );
                    return 1;
                })
                .then(CommandManager.argument("value", IntegerArgumentType.integer(min, max))
                        .executes(context -> {
                            int value = IntegerArgumentType.getInteger(context, "value");
                            setter.accept(value);
                            context.getSource().sendFeedback(
                                    () -> showSeconds
                                            ? Text.translatable(
                                                    "command.xiaohez.config." + name + ".set",
                                                    value, ticksToSeconds(value))
                                            : Text.translatable(
                                                    "command.xiaohez.config." + name + ".set",
                                                    value),
                                    true
                            );
                            return 1;
                        }));
    }

    private static String ticksToSeconds(int ticks) {
        return String.format("%.1f", ticks / 20.0D);
    }
}
