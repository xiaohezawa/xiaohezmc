package bck.xahz.fabricmc.demo.def.network;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.wand.WandCasting;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** 网络包：客户端「我要放第 N 个法术」→ 服务端；服务端「你的魔力现在是 X」→ 客户端。 */
public final class ModPackets {
    public static final Identifier CAST_SPELL = XiaohezMod.id("cast_spell");
    public static final Identifier MANA = XiaohezMod.id("mana");
    /** 客户端点验证台上的勾：请求这根法杖的技能树数据。 */
    public static final Identifier REQUEST_TREE = XiaohezMod.id("request_tree");
    /** 服务端回：技能树数据。 */
    public static final Identifier SPELL_TREE = XiaohezMod.id("spell_tree");

    private ModPackets() {
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(CAST_SPELL, (server, player, handler, buf, sender) -> {
            int slot = buf.readByte();
            server.execute(() -> WandCasting.cast(player, slot));
        });
        ServerPlayNetworking.registerGlobalReceiver(REQUEST_TREE, (server, player, handler, buf, sender) -> {
            server.execute(() -> {
                if (!(player.currentScreenHandler instanceof bck.xahz.fabricmc.demo.def.screen.CheckerScreenHandler checker)) {
                    return;
                }
                ItemStack wand = checker.wandStack();
                if (!(wand.getItem() instanceof bck.xahz.fabricmc.demo.def.item.WandItem)) {
                    player.sendMessage(net.minecraft.text.Text.translatable("message.xiaohez.checker.no_wand"), true);
                    return;
                }
                sendTree(player, SpellTreeData.of(wand));
            });
        });
    }

    public static void sendTree(ServerPlayerEntity player, SpellTreeData data) {
        PacketByteBuf buf = PacketByteBufs.create();
        data.write(buf);
        ServerPlayNetworking.send(player, SPELL_TREE, buf);
    }

    public static void sendMana(ServerPlayerEntity player, int mana) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(mana);
        ServerPlayNetworking.send(player, MANA, buf);
    }
}
