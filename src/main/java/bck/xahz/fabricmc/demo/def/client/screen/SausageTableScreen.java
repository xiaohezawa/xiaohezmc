package bck.xahz.fabricmc.demo.def.client.screen;

import bck.xahz.fabricmc.demo.def.screen.SausageTableScreenHandler;
import net.minecraft.client.gui.screen.ingame.AbstractFurnaceScreen;
import net.minecraft.client.gui.screen.recipebook.FurnaceRecipeBookScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * 香肠制作台的客户端界面，继承原版 {@link AbstractFurnaceScreen}。
 *
 * <p>贴图直接借原版熔炉的 gui 图，配方书按钮也复用熔炉那一套，所以这里只需要把标题换成香肠制作台。
 */
public class SausageTableScreen extends AbstractFurnaceScreen<SausageTableScreenHandler> {
    private static final Identifier TEXTURE = new Identifier("textures/gui/container/furnace.png");

    public SausageTableScreen(SausageTableScreenHandler handler, PlayerInventory playerInventory, Text title) {
        super(handler, new FurnaceRecipeBookScreen(), playerInventory, title, TEXTURE);
    }
}
