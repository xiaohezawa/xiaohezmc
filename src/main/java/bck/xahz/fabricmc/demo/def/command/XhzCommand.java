package bck.xahz.fabricmc.demo.def.command;

import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Map;

/**
 * 注册 {@code /xhz} 与 {@code /xiaohez xhz}。
 *
 * <p>Brigadier 的字面量不能含冒号，所以命名空间写法用 {@code /xiaohez xhz} 表达，
 * 短名就是 {@code /xhz}。4.0.0 起配置按分类读写：</p>
 *
 * <pre>
 * /xhz config                 列出所有分类
 * /xhz config magic           列出 magic 分类下所有键与当前值
 * /xhz config magic mana_max 200
 * /xhz config qi range 8
 * /xhz funny on|off           整蛊模式开关
 * /xhzguide [物品id]          模组物品帮助（无权限要求，见 {@link GuidanceCommand}）
 * </pre>
 */
public final class XhzCommand {
    private XhzCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(build("xhz"));

            // 物品帮助（5.2.0 起物品 tooltip 全部去掉，作用统一在这里查）：
            //   /xhzguide（简写）  /xiaohezguidance（全名）  /xiaohez guidance（命名空间风格）
            // 冒号写法 /xiaohez:xiaohezguidance 在游戏里用不了：原版命令解析器会把第一个 token
            // 按冒号切开当命名空间处理，所以这种字面量根本走不到，不要再加回来。
            dispatcher.register(GuidanceCommand.build("xhzguide"));
            dispatcher.register(GuidanceCommand.build("xiaohezguidance"));

            // /xiaohez ... 作为命名空间风格的长写法；根节点本身没有执行器，权限只加在 xhz 子命令上，
            // 这样「物品帮助」对普通玩家也是可用的。
            dispatcher.register(CommandManager.literal("xiaohez")
                    .then(build("xhz"))
                    .then(GuidanceCommand.node()));
        });
    }

    private static LiteralArgumentBuilder<ServerCommandSource> build(String name) {
        return CommandManager.literal(name)
                .requires(source -> source.hasPermissionLevel(2))
                .then(config())
                .then(funny())
                .then(volando());
    }

    /** /xhz volando、/xhz back：门的备用出入口，也是测试用。 */
    private static LiteralArgumentBuilder<ServerCommandSource> volando() {
        return CommandManager.literal("volando")
                .then(CommandManager.literal("enter").executes(context -> {
                    bck.xahz.fabricmc.demo.def.world.VolandoPortal.enterDimension(context.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("back").executes(context -> {
                    bck.xahz.fabricmc.demo.def.world.VolandoPortal.leaveDimension(context.getSource().getPlayerOrThrow());
                    return 1;
                }));
    }

    // ---------------- /xhz config ----------------

    private static LiteralArgumentBuilder<ServerCommandSource> config() {
        LiteralArgumentBuilder<ServerCommandSource> config = CommandManager.literal("config")
                .executes(context -> {
                    ServerCommandSource source = context.getSource();
                    source.sendFeedback(() -> Text.translatable("command.xiaohez.config.usage"), false);
                    for (String category : XiaohezConfig.settings().keySet()) {
                        source.sendFeedback(
                                () -> Text.translatable("command.xiaohez.config.category_line",
                                        category, XiaohezConfig.settings().get(category).size()),
                                false);
                    }
                    return 1;
                });

        for (Map.Entry<String, Map<String, XiaohezConfig.IntSetting>> entry : XiaohezConfig.settings().entrySet()) {
            config.then(categoryNode(entry.getKey(), entry.getValue()));
        }
        return config;
    }

    private static LiteralArgumentBuilder<ServerCommandSource> categoryNode(
            String name, Map<String, XiaohezConfig.IntSetting> settings) {
        LiteralArgumentBuilder<ServerCommandSource> node = CommandManager.literal(name)
                .executes(context -> {
                    ServerCommandSource source = context.getSource();
                    source.sendFeedback(
                            () -> Text.translatable("command.xiaohez.config.header",
                                    Text.translatable("command.xiaohez.config.category." + name)),
                            false);
                    for (XiaohezConfig.IntSetting setting : settings.values()) {
                        source.sendFeedback(
                                () -> Text.translatable("command.xiaohez.config.entry",
                                        setting.key(), setting.get().getAsInt()),
                                false);
                    }
                    return 1;
                });

        for (XiaohezConfig.IntSetting setting : settings.values()) {
            node.then(CommandManager.literal(setting.key())
                    .executes(context -> {
                        context.getSource().sendFeedback(
                                () -> Text.translatable("command.xiaohez.config.current",
                                        setting.category(), setting.key(), setting.get().getAsInt()),
                                false);
                        return 1;
                    })
                    .then(CommandManager.argument("value", IntegerArgumentType.integer(setting.min(), setting.max()))
                            .executes(context -> {
                                int value = IntegerArgumentType.getInteger(context, "value");
                                setting.get(); // 触发一次懒加载，避免命令里读到的和文件不一致
                                setting.set().accept(value);
                                XiaohezConfig.save();
                                context.getSource().sendFeedback(
                                        () -> Text.translatable("command.xiaohez.config.set",
                                                setting.category(), setting.key(), value),
                                        true);
                                return 1;
                            })));
        }
        return node;
    }

    // ---------------- /xhz funny ----------------

    private static LiteralArgumentBuilder<ServerCommandSource> funny() {
        return CommandManager.literal("funny")
                .executes(context -> {
                    boolean on = XiaohezConfig.funny().enabled;
                    context.getSource().sendFeedback(() -> Text.translatable(funnyKey(on)), false);
                    return 1;
                })
                .then(CommandManager.literal("on").executes(context -> setFunny(context.getSource(), true)))
                .then(CommandManager.literal("off").executes(context -> setFunny(context.getSource(), false)));
    }

    private static int setFunny(ServerCommandSource source, boolean value) {
        XiaohezConfig.setFunny(value);
        source.sendFeedback(() -> Text.translatable(funnyKey(value)), true);
        return 1;
    }

    private static String funnyKey(boolean on) {
        return on ? "command.xiaohez.funny.on" : "command.xiaohez.funny.off";
    }
}
