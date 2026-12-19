package bck.xahz.fabricmc.demo.def.client.render;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.client.render.entity.BoatEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.Identifier;

/**
 * 船体渲染：模型、动画、划桨相位全部沿用原版 {@link BoatEntityRenderer}（木船的模型），
 * 只把贴图换成圆石的。原版的 {@code getTexture} 是 public 且渲染时走的就是它，
 * 所以覆写一个方法就够，不需要抄整段 render。
 */
public class DriedStoneBoatRenderer extends BoatEntityRenderer {
    private static final Identifier TEXTURE = XiaohezMod.id("textures/entity/boat/dried_stone.png");

    public DriedStoneBoatRenderer(EntityRendererFactory.Context context) {
        super(context, false);
    }

    @Override
    public Identifier getTexture(BoatEntity boat) {
        return TEXTURE;
    }
}
