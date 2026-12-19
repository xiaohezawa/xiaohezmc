package bck.xahz.fabricmc.demo.def.client.screen;

import bck.xahz.fabricmc.demo.def.screen.WandTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * 施法台界面：背景直接借用原版锻造台（{@code smithing.png}），槽位坐标也照抄锻造台，
 * 所以左边正好三个格子 + 中间箭头 + 右边一格成品，不多不少。
 *
 * <p>锻造台界面里那个盔甲预览是原版界面自己额外画上去的，这里不画，也就不会出现。</p>
 */
public class WandTableScreen extends HandledScreen<WandTableScreenHandler> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/gui/container/smithing.png");

    public WandTableScreen(WandTableScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (this.width - this.backgroundWidth) / 2;
        int y = (this.height - this.backgroundHeight) / 2;
        context.drawTexture(TEXTURE, x, y, 0, 0, this.backgroundWidth, this.backgroundHeight);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
