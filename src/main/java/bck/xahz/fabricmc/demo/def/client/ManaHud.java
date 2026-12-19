package bck.xahz.fabricmc.demo.def.client;

import bck.xahz.fabricmc.demo.def.network.ModPackets;
import bck.xahz.fabricmc.demo.def.wand.ManaManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** 魔力显示：蓄力中一直显示，施法后（魔力有变化）再显示 3 秒。位置在快捷栏正上方居中。 */
public final class ManaHud {
    private static final int SHOW_TICKS = 60;
    private static final int COLOR = 0x66CCFF;

    private static int mana = ManaManager.max();
    private static long showUntil;

    private ManaHud() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ModPackets.MANA, (client, handler, buf, sender) -> {
            int value = buf.readInt();
            client.execute(() -> {
                mana = value;
                if (client.world != null) {
                    showUntil = client.world.getTime() + SHOW_TICKS;
                }
            });
        });
        HudRenderCallback.EVENT.register((context, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) {
                return;
            }
            if (!WandKeys.isCharging() && (client.world == null || client.world.getTime() > showUntil)) {
                return;
            }
            Text text = Text.translatable("xiaohez.mana.display", mana, ManaManager.max());
            int x = (context.getScaledWindowWidth() - client.textRenderer.getWidth(text)) / 2;
            int y = context.getScaledWindowHeight() - 62;
            context.drawTextWithShadow(client.textRenderer, text, x, y, COLOR);
        });
    }
}
