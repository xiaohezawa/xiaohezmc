package bck.xahz.fabricmc.demo.def.client;

import bck.xahz.fabricmc.demo.def.item.WandItem;
import bck.xahz.fabricmc.demo.def.network.ModPackets;
import bck.xahz.fabricmc.demo.def.wand.WandSpells;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/**
 * 七个法术槽的按键，默认小键盘 1-7（可在原版「选项 → 按键」里改）。
 * 瞬发法术按下即发包；蓄力法术先播 2 秒抬手动作，结束后才发包。服务端才是权威。
 */
public final class WandKeys {
    public static final int SLOT_COUNT = 7;
    public static final int CHARGE_TICKS = 40;

    private static final KeyBinding[] KEYS = new KeyBinding[SLOT_COUNT];
    private static int chargingSlot = -1;
    private static long chargeEnd;

    private WandKeys() {
    }

    public static boolean isCharging() {
        return chargingSlot >= 0;
    }

    public static void register() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.xiaohez.spell_" + (i + 1), InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_1 + i, "key.categories.xiaohez"));
        }
        ClientTickEvents.END_CLIENT_TICK.register(WandKeys::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            cancel(client);
            return;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            while (KEYS[i].wasPressed()) {
                begin(client, i);
            }
        }
        if (chargingSlot >= 0) {
            if (wandOf(client) == null) {
                cancel(client);
                return;
            }
            if (client.world.getTime() >= chargeEnd) {
                release(client);
            }
        }
    }

    private static void begin(MinecraftClient client, int slot) {
        ItemStack wand = wandOf(client);
        if (wand == null) {
            return;
        }
        WandSpells.Entry entry = WandSpells.entry(wand, slot).orElse(null);
        if (entry == null) {
            client.player.sendMessage(Text.translatable("message.xiaohez.wand.empty", slot + 1), true);
            return;
        }
        if (entry.spell().charged()) {
            chargingSlot = slot;
            chargeEnd = client.world.getTime() + CHARGE_TICKS;
            client.player.setCurrentHand(Hand.MAIN_HAND);
        } else {
            send(slot);
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static void release(MinecraftClient client) {
        int slot = chargingSlot;
        cancel(client);
        send(slot);
        if (client.player != null) {
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static void cancel(MinecraftClient client) {
        chargingSlot = -1;
        if (client.player != null && client.player.isUsingItem()) {
            client.player.clearActiveItem();
        }
    }

    private static ItemStack wandOf(MinecraftClient client) {
        if (client.player.getMainHandStack().getItem() instanceof WandItem) {
            return client.player.getMainHandStack();
        }
        if (client.player.getOffHandStack().getItem() instanceof WandItem) {
            return client.player.getOffHandStack();
        }
        return null;
    }

    private static void send(int slot) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(slot);
        ClientPlayNetworking.send(ModPackets.CAST_SPELL, buf);
    }
}
