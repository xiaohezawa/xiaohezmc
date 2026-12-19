package bck.xahz.fabricmc.demo.def.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandSource;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 物品帮助：{@code /xhzguide} 列出模组全部物品，{@code /xhzguide <物品id>} 看单个。
 *
 * <p>5.2.0 起物品的悬浮介绍（tooltip）全部去掉了，物品的作用统一在这里查——
 * 所以这个命令是玩家认识模组物品的唯一入口，不要求权限等级。</p>
 *
 * <pre>
 * /xhzguide                     列出全部物品（名称 + id + 一句话说明）
 * /xhzguide stone_helmet        查看单个，id 可省略 xiaohez: 前缀
 * /xhzguide xiaohez:waystone    带命名空间也行
 * </pre>
 *
 * <p>说明文字不写死在代码里，而是走语言文件 {@code guidance.xiaohez.<id>}，
 * 这样中英文各自维护、改文案不用重新编译逻辑。物品清单也不写死：直接遍历
 * {@link Registries#ITEM} 取 {@code xiaohez} 命名空间下的全部物品，
 * 以后加了新物品只要补一条语言键就会自动出现在列表里。</p>
 */
public final class GuidanceCommand {
    /** 本模组的命名空间。 */
    private static final String MODID = "xiaohez";
    /** 说明文字的键前缀，完整的键是 {@code guidance.xiaohez.<物品id>}。 */
    private static final String KEY_PREFIX = "guidance." + MODID + ".";

    /** 补全：路径与完整 id 都给，玩家打一半也能选。 */
    private static final SuggestionProvider<ServerCommandSource> SUGGESTIONS = (context, builder) -> {
        List<String> names = new ArrayList<>();
        for (Item item : modItems()) {
            String path = Registries.ITEM.getId(item).getPath();
            names.add(path);
            names.add(MODID + ":" + path);
        }
        return CommandSource.suggestMatching(names, builder);
    };

    private GuidanceCommand() {
    }

    /** 独立命令（{@code /xhzguide}、{@code /xiaohezguidance}）。 */
    public static LiteralArgumentBuilder<ServerCommandSource> build(String name) {
        return CommandManager.literal(name)
                .executes(context -> listAll(context.getSource()))
                .then(CommandManager.argument("id", StringArgumentType.word())
                        .suggests(SUGGESTIONS)
                        .executes(context -> showOne(context.getSource(), StringArgumentType.getString(context, "id"))));
    }

    /** {@code /xiaohez guidance} 这种挂在 xiaohez 根命令下的写法。 */
    public static LiteralArgumentBuilder<ServerCommandSource> node() {
        return build("guidance");
    }

    /** 模组命名空间下的全部物品，按 id 字母序，保证每次输出顺序一致。 */
    private static List<Item> modItems() {
        List<Item> items = new ArrayList<>();
        for (Item item : Registries.ITEM) {
            if (MODID.equals(Registries.ITEM.getId(item).getNamespace())) {
                items.add(item);
            }
        }
        items.sort(Comparator.comparing(item -> Registries.ITEM.getId(item).getPath()));
        return items;
    }

    private static int listAll(ServerCommandSource source) {
        List<Item> items = modItems();
        source.sendFeedback(() -> Text.translatable("command.xiaohez.guidance.header", items.size())
                .formatted(Formatting.GOLD), false);
        for (Item item : items) {
            Identifier id = Registries.ITEM.getId(item);
            MutableText line = Text.literal("• ").formatted(Formatting.DARK_GRAY)
                    .append(Text.translatable(item.getTranslationKey()).formatted(Formatting.AQUA))
                    .append(Text.literal("  "))
                    .append(idText(id));
            line.append(Text.literal("  "));
            line.append(description(id.getPath()));
            source.sendFeedback(() -> line, false);
        }
        source.sendFeedback(() -> Text.translatable("command.xiaohez.guidance.hint")
                .formatted(Formatting.GRAY), false);
        return items.size();
    }

    private static int showOne(ServerCommandSource source, String rawId) {
        Identifier id = resolve(rawId);
        if (id == null || Registries.ITEM.getOrEmpty(id).isEmpty()) {
            source.sendError(Text.translatable("command.xiaohez.guidance.not_found", rawId));
            return 0;
        }
        Item item = Registries.ITEM.get(id);
        source.sendFeedback(() -> Text.translatable("command.xiaohez.guidance.detail_header",
                Text.translatable(item.getTranslationKey()).formatted(Formatting.AQUA),
                idText(id)).formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> description(id.getPath()), false);
        source.sendFeedback(() -> Text.translatable("command.xiaohez.guidance.detail_hint",
                "/xhzguide " + id.getPath()).formatted(Formatting.GRAY), false);
        return 1;
    }

    /** 允许省略命名空间；带别的命名空间（例如 minecraft:stone）原样返回。 */
    private static Identifier resolve(String rawId) {
        String text = rawId.trim();
        if (text.isEmpty()) {
            return null;
        }
        Identifier id = text.indexOf(':') >= 0 ? Identifier.tryParse(text) : Identifier.tryParse(MODID + ":" + text);
        return id;
    }

    /**
     * 物品说明，键为 {@code guidance.xiaohez.<物品id>}。
     * 每个已注册物品都在 zh_cn / en_us 里写了对应文案，缺键属于打包疏漏（构建时校验），
     * 这里不做运行时兜底也是为了避免在聊天框里把键名当真说明显示。
     */
    private static MutableText description(String path) {
        return Text.translatable(KEY_PREFIX + path).formatted(Formatting.WHITE);
    }

    /** id 用深灰显示，鼠标悬停提示「点击查看」，点了直接跑单物品查询。 */
    private static MutableText idText(Identifier id) {
        return Text.literal(id.toString())
                .setStyle(Style.EMPTY
                        .withColor(Formatting.DARK_GRAY)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xhzguide " + id.getPath()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Text.translatable("command.xiaohez.guidance.click_hint"))));
    }
}