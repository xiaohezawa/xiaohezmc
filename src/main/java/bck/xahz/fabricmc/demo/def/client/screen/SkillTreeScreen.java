package bck.xahz.fabricmc.demo.def.client.screen;

import bck.xahz.fabricmc.demo.def.item.ModItems;
import bck.xahz.fabricmc.demo.def.network.SpellTreeData;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 技能树：抄成就页的骨架（一排节点 + 连线 + 悬停说明），内容自己画。
 *
 * <p>最左边是「您的施法杖」，往右一条总线接到所有法术；每个法术再往右是自己更高的等级。
 * 有前置的法术不再占主线，而是挂在它前置法术对应等级节点的下面（例如老吴撼地掌挂在唤天 II 上），
 * 前置达标只是让它「看得懂」，自己那一级还得亲自施法练出来。</p>
 *
 * <p>界面可以用鼠标左键长按拖动来平移。</p>
 */
public class SkillTreeScreen extends Screen {
    private static final int NODE = 24;
    private static final int ROW = 30;
    private static final int LEVEL_GAP = 52;
    private static final int ROOT_X = 28;
    private static final int SPELL_X = 120;
    /** 分支节点比主线低多少，避免和前置那一行重叠。 */
    private static final int BRANCH_DROP = 18;

    private static final int LINE = 0xFF5A5A6E;
    private static final int LINE_PREREQ = 0xFF8C4BFF;
    private static final int FRAME_ON = 0xFF8C4BFF;
    private static final int FRAME_LOCKED = 0xFF8E4B3A;
    private static final int FRAME_OFF = 0xFF3A3A44;
    private static final int FILL = 0xFF1E1E28;

    private final SpellTreeData data;
    private final Map<String, ItemStack> icons = new HashMap<>();
    private int scroll;
    private int panX;
    private int panY;
    private boolean dragging;
    private double lastMouseX;
    private double lastMouseY;
    private String selected;

    private record Node(String path, int level, int x, int y, SpellTreeData.Entry entry, boolean levelNode) {
    }

    public SkillTreeScreen(SpellTreeData data) {
        super(Text.translatable("gui.xiaohez.tree.title"));
        this.data = data;
        for (SpellTreeData.Entry entry : data.entries) {
            this.icons.put(entry.path(), iconFor(entry.path()));
        }
        this.selected = data.entries.isEmpty() ? null : data.entries.get(0).path();
    }

    private static ItemStack iconFor(String path) {
        return switch (path) {
            case "quake_palm" -> new ItemStack(Items.ANVIL);
            case "sacrifice" -> new ItemStack(ModItems.LIFE_GEM);
            case "ignite" -> new ItemStack(Items.BLAZE_POWDER);
            case "weather" -> new ItemStack(Items.WATER_BUCKET);
            case "lightning" -> new ItemStack(Items.LIGHTNING_ROD);
            case "summon" -> new ItemStack(Items.BONE);
            case "hukou" -> new ItemStack(Items.WRITABLE_BOOK);
            case "enderstep" -> new ItemStack(Items.ENDER_PEARL);
            case "voidgaze" -> new ItemStack(Items.SHULKER_SHELL);
            case "torrent" -> new ItemStack(Items.TRIDENT);
            default -> new ItemStack(Items.BARRIER);
        };
    }

    private int contentTop() {
        int total = this.data.entries.size() * ROW;
        return Math.max(30, (this.height - total) / 2 + this.scroll + this.panY);
    }

    private SpellTreeData.Entry entryOf(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        for (SpellTreeData.Entry entry : this.data.entries) {
            if (entry.path().equals(path)) {
                return entry;
            }
        }
        return null;
    }

    /** 有前置的法术往右挪到「前置那一级」的列，看起来就像从那里分出来的枝。 */
    private int baseX(SpellTreeData.Entry entry) {
        if (!entry.hasPrereq()) {
            return SPELL_X;
        }
        int level = Math.max(1, entry.prereqLevel());
        return SPELL_X + (level - 1) * LEVEL_GAP;
    }

    private List<Node> nodes() {
        List<Node> list = new ArrayList<>();
        int top = contentTop();
        for (int i = 0; i < this.data.entries.size(); i++) {
            SpellTreeData.Entry entry = this.data.entries.get(i);
            int y = top + i * ROW;
            int x = baseX(entry) + this.panX;
            if (entry.hasPrereq()) {
                y += BRANCH_DROP;
            }
            list.add(new Node(entry.path(), Math.max(1, entry.level()), x, y, entry, false));
            for (int lv = 2; lv <= entry.maxLevel(); lv++) {
                list.add(new Node(entry.path(), lv, x + (lv - 1) * LEVEL_GAP, y, entry, true));
            }
        }
        return list;
    }

    private Node findNode(List<Node> all, String path, int level) {
        for (Node node : all) {
            if (node.path().equals(path) && node.level() == level) {
                return node;
            }
        }
        for (Node node : all) {
            if (node.path().equals(path) && !node.levelNode()) {
                return node;
            }
        }
        return null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        int centerY = this.height / 2 - NODE / 2 + this.panY;
        int rootX = ROOT_X + this.panX;
        List<Node> all = nodes();

        // 根 → 总线 → 每个法术的横枝
        context.fill(rootX + NODE, centerY + NODE / 2 - 1, SPELL_X + this.panX - 6, centerY + NODE / 2, LINE);
        if (!all.isEmpty()) {
            int first = all.get(0).y() + NODE / 2;
            int last = all.get(all.size() - 1).y() + NODE / 2;
            context.fill(SPELL_X + this.panX - 7, Math.min(first, centerY + NODE / 2), SPELL_X + this.panX - 6,
                    Math.max(last, centerY + NODE / 2), LINE);
        }

        // 前置连线：从前置那一级的节点，竖直落到分支节点，再横向接过去
        for (Node node : all) {
            if (node.levelNode() || !node.entry().hasPrereq()) {
                continue;
            }
            Node source = findNode(all, node.entry().prereqPath(), node.entry().prereqLevel());
            if (source == null) {
                continue;
            }
            int fromX = source.x() + NODE / 2;
            int fromY = source.y() + NODE;
            int toX = node.x() + NODE / 2;
            int toY = node.y();
            context.fill(fromX - 1, fromY, fromX, toY, LINE_PREREQ);
            context.fill(Math.min(fromX, toX), toY - 1, Math.max(fromX, toX), toY, LINE_PREREQ);
            context.fill(toX - 1, toY - 1, toX, toY + 1, LINE_PREREQ);
        }

        for (Node node : all) {
            int cy = node.y() + NODE / 2;
            if (node.levelNode()) {
                context.fill(node.x() - LEVEL_GAP + NODE, cy - 1, node.x(), cy, LINE);
            } else {
                context.fill(SPELL_X + this.panX - 6, cy - 1, node.x(), cy, LINE);
            }
        }

        // 根节点
        context.fill(rootX, centerY, rootX + NODE, centerY + NODE, FILL);
        outline(context, rootX, centerY, NODE, 0xFFD8D8E8);
        ItemStack wand = wandStack();
        if (!wand.isEmpty()) {
            context.drawItem(wand, rootX + 4, centerY + 4);
        }
        context.drawTextWithShadow(this.textRenderer, Text.translatable("gui.xiaohez.tree.root"),
                rootX - 2, centerY + NODE + 3, 0xFFB9B9C9);

        Node hovered = null;
        for (Node node : all) {
            boolean hover = inside(mouseX, mouseY, node.x(), node.y());
            if (hover) {
                hovered = node;
            }
            boolean gray = node.levelNode() && node.level() > node.entry().level();
            int frame;
            if (!node.entry().known() || gray) {
                frame = FRAME_OFF;
            } else if (isUnlockedNow(node.entry())) {
                frame = FRAME_ON;
            } else {
                frame = FRAME_LOCKED;
            }
            context.fill(node.x(), node.y(), node.x() + NODE, node.y() + NODE, FILL);
            outline(context, node.x(), node.y(), NODE, hover ? 0xFFFFFFFF : frame);
            if (node.levelNode()) {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(String.valueOf(node.level())),
                        node.x() + NODE / 2, node.y() + 8, gray ? 0xFF6A6A7A : 0xFFE8E8F0);
            } else if (node.entry().known()) {
                context.drawItem(this.icons.getOrDefault(node.path(), new ItemStack(Items.BARRIER)),
                        node.x() + 4, node.y() + 4);
            } else {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("spell.xiaohez.unknown"),
                        node.x() + NODE / 2, node.y() + 8, 0xFF8C4BFF);
            }
        }

        drawSidePanel(context);

        if (hovered != null) {
            context.drawTooltip(this.textRenderer, tooltipFor(hovered), mouseX, mouseY);
        } else if (inside(mouseX, mouseY, rootX, centerY) && !wand.isEmpty()) {
            context.drawTooltip(this.textRenderer,
                    List.of(Text.translatable("gui.xiaohez.tree.root"), wand.getName()), mouseX, mouseY);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    /**
     * 这一格现在算不算「已解锁」：前置满足才有资格，但前置满足不等于会了，
     * 得自己施放过（有经验）才算真解锁。
     */
    private boolean isUnlockedNow(SpellTreeData.Entry entry) {
        if (!entry.known() || !entry.unlocked()) {
            return false;
        }
        return !entry.hasPrereq() || entry.xp() > 0;
    }

    private void outline(DrawContext context, int x, int y, int size, int color) {
        context.fill(x, y, x + size, y + 1, color);
        context.fill(x, y + size - 1, x + size, y + size, color);
        context.fill(x, y, x + 1, y + size, color);
        context.fill(x + size - 1, y, x + size, y + size, color);
    }

    /** 宽高不一样的边框（侧边栏、经验条）。 */
    private void outlineRect(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    private boolean inside(int mx, int my, int x, int y) {
        return mx >= x && mx < x + NODE && my >= y && my < y + NODE;
    }

    private ItemStack wandStack() {
        Identifier id = Identifier.tryParse(this.data.wandItemId);
        if (id == null || !Registries.ITEM.containsId(id)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(Registries.ITEM.get(id));
    }

    private List<Text> tooltipFor(Node node) {
        List<Text> lines = new ArrayList<>();
        if (!node.entry().known()) {
            lines.add(Text.translatable("spell.xiaohez.unknown"));
            return lines;
        }
        lines.add(Text.translatable("spell.xiaohez." + node.path()));
        lines.add(Text.translatable("gui.xiaohez.tree.level", node.level()));
        if (node.levelNode() && node.level() > node.entry().level()) {
            lines.add(Text.translatable("gui.xiaohez.tree.locked"));
        }
        if (node.entry().hasPrereq()) {
            lines.add(Text.translatable("gui.xiaohez.tree.branch",
                    Text.translatable("spell.xiaohez." + node.entry().prereqPath()), node.entry().prereqLevel()));
        }
        if (!node.entry().unlocked()) {
            lines.add(Text.translatable("gui.xiaohez.tree.prereq",
                    Text.translatable("spell.xiaohez." + node.entry().prereqPath()), node.entry().prereqLevel()));
        } else if (node.entry().hasPrereq() && node.entry().xp() == 0) {
            lines.add(Text.translatable("gui.xiaohez.tree.cast_first"));
        }
        return lines;
    }

    private void drawSidePanel(DrawContext context) {
        int x = this.width - 168;
        int y = 32;
        int w = 152;
        int h = 116;
        context.fill(x, y, x + w, y + h, 0xFF15151E);
        outlineRect(context, x, y, w, h, 0xFF5A5A6E);
        SpellTreeData.Entry entry = this.data.entries.stream()
                .filter(e -> e.path().equals(this.selected)).findFirst().orElse(null);
        if (entry == null) {
            return;
        }
        Text name = entry.known()
                ? Text.translatable("spell.xiaohez." + entry.path())
                : Text.translatable("spell.xiaohez.unknown");
        context.drawTextWithShadow(this.textRenderer, name, x + 8, y + 8, 0xFFE8E8F0);
        int barX = x + 8;
        int barY = y + 26;
        int barW = w - 16;
        context.fill(barX, barY, barX + barW, barY + 8, 0xFF2A2A36);
        if (entry.known() && entry.needXp() > 0) {
            int filled = (int) Math.min(barW, Math.round(barW * (entry.xp() / (double) entry.needXp())));
            context.fill(barX, barY, barX + filled, barY + 8, 0xFF8C4BFF);
        }
        outlineRect(context, barX, barY, barW, 8, 0xFF3A3A44);
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("gui.xiaohez.tree.xp", entry.xp(), entry.needXp()), barX, barY + 12, 0xFFB9B9C9);
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("gui.xiaohez.tree.current", entry.level()), x + 8, y + 50, 0xFFE8E8F0);
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("gui.xiaohez.tree.next", entry.needXp()), x + 8, y + 64, 0xFFB9B9C9);
        context.drawTextWithShadow(this.textRenderer, Text.literal("xiaohez"), x + 8, y + 92, 0xFF55AAFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Node node : nodes()) {
            if (inside((int) mouseX, (int) mouseY, node.x(), node.y())) {
                this.selected = node.path();
                return true;
            }
        }
        if (button == 0) {
            this.dragging = true;
            this.lastMouseX = mouseX;
            this.lastMouseY = mouseY;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.dragging && button == 0) {
            this.panX += (int) Math.round(mouseX - this.lastMouseX);
            this.panY += (int) Math.round(mouseY - this.lastMouseY);
            this.lastMouseX = mouseX;
            this.lastMouseY = mouseY;
            clampPan();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void clampPan() {
        int maxX = Math.max(80, this.width / 2);
        this.panX = Math.max(-maxX, Math.min(maxX, this.panX));
        int maxY = Math.max(80, this.data.entries.size() * ROW);
        this.panY = Math.max(-maxY, Math.min(maxY, this.panY));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int overflow = Math.max(0, this.data.entries.size() * ROW - (this.height - 80));
        this.scroll += (int) (amount * 12);
        this.scroll = Math.max(-overflow, Math.min(0, this.scroll));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
