package bck.xahz.fabricmc.demo.def.mixin.client;

import bck.xahz.fabricmc.demo.def.entity.DriedStoneBoatEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BackgroundRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 坐在石头船里、人已经没入水中时，把水下雾推远——这就是「更清晰的水下视野」。
 *
 * <p>原版水下雾是 {@code BackgroundRenderer.applyFog} 按 {@code FogType.WATER} 算出来的；
 * 这里在它算完之后覆盖雾的起止距离，取值与原版潮涌核心（conduit power）给的那档一致：
 * 起点 -8、终点跟着视距走。船上没下水时不碰任何雾参数。</p>
 */
@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void xiaohez$clearWaterVision(CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || !(player.getVehicle() instanceof DriedStoneBoatEntity)) {
            return;
        }
        if (!player.isSubmergedInWater()) {
            return;
        }
        RenderSystem.setShaderFogStart(-8.0F);
        RenderSystem.setShaderFogEnd(Math.max(64.0F, client.options.getViewDistance().getValue() * 16.0F * 0.6F));
    }
}
