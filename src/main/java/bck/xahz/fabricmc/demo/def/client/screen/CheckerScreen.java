package bck.xahz.fabricmc.demo.def.client.screen;

import bck.xahz.fabricmc.demo.def.network.ModPackets;
import bck.xahz.fabricmc.demo.def.screen.CheckerScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * 验证台界面：自己画一个素色面板（不借任何原版容器贴图），
 * 正中间一个槽，右边一个原版信标那张绿色勾按钮，点它就请求技能树数据。
 */
public class CheckerScreen extends HandledScreen<CheckerScreenHandler> {
    /** 从原版信标界面那张贴图里抠出来的绿色勾，做成 22×66（常态 / 悬停 / 不可用）。 */
    private static final Identifier CONFIRM_TEXTURE = new Identifier("xiaohez", "textures/gui/checker_button.png");
    private static final int CONFIRM_U = 0;
    private static final int CONFIRM_V = 0;
    private static final int CONFIRM_SIZE = 22;

    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_DARK = 0xFF8B8B8B;
    private static final int SLOT_FILL = 0xFF8B8B8B;
    private static final int SLOT_EDGE = 0xFF373737;

    public CheckerScreen(CheckerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 176;
        this.backgroundHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = (this.width - this.backgroundWidth) / 2;
        int y = (this.height - this.backgroundHeight) / 2;
        this.addDrawableChild(new TexturedButtonWidget(
                x + CheckerScreenHandler.WAND_X + 26, y + CheckerScreenHandler.WAND_Y - 2,
                CONFIRM_SIZE, CONFIRM_SIZE, CONFIRM_U, CONFIRM_V, CONFIRM_SIZE,
                CONFIRM_TEXTURE, CONFIRM_SIZE, CONFIRM_SIZE * 3,
                button -> ClientPlayNetworking.send(ModPackets.REQUEST_TREE, PacketByteBufs.create())));
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (this.width - this.backgroundWidth) / 2;
        int y = (this.height - this.backgroundHeight) / 2;
        context.fill(x, y, x + this.backgroundWidth, y + this.backgroundHeight, PANEL);
        context.fill(x, y, x + this.backgroundWidth, y + 1, PANEL_DARK);
        context.fill(x, y + this.backgroundHeight - 1, x + this.backgroundWidth, y + this.backgroundHeight, PANEL_DARK);
        context.fill(x, y, x + 1, y + this.backgroundHeight, PANEL_DARK);
        context.fill(x + this.backgroundWidth - 1, y, x + this.backgroundWidth, y + this.backgroundHeight, PANEL_DARK);
        int sx = x + CheckerScreenHandler.WAND_X - 1;
        int sy = y + CheckerScreenHandler.WAND_Y - 1;
        context.fill(sx, sy, sx + 18, sy + 18, SLOT_EDGE);
        context.fill(sx + 1, sy + 1, sx + 17, sy + 17, SLOT_FILL);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        int top = this.height / 2 - this.backgroundHeight / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, top + 8, 0x404040);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("gui.xiaohez.checker.hint"), this.width / 2, top + 20, 0x606060);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }

    /** 原版会把容器标题画在左上，这里自己画了居中标题，压掉默认的。 */
    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
    }
}
