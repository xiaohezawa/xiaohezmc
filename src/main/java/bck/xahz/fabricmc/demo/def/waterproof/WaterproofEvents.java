package bck.xahz.fabricmc.demo.def.waterproof;

import bck.xahz.fabricmc.demo.def.entity.DriedStoneBoatEntity;
import bck.xahz.fabricmc.demo.def.item.StoneArmorItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 「石头能防水」这条大版本的统一结算点。
 *
 * <p>防水（waterproof）只有一个含义：<b>水灌不进来，所以永远不会溺水</b>——
 * 氧气槽一直是满的，自然也不会吃溺水伤害。满足下面任意一条即为防水：</p>
 * <ul>
 *   <li>身上四个盔甲槽里任意一件是圆石套（{@link StoneArmorItem}）；</li>
 *   <li>正坐在「桨借石」船上（{@link DriedStoneBoatEntity}）——石头船会沉，但船舱不进的水。</li>
 * </ul>
 *
 * <p>做法是每 tick 把氧气补满，而不是去拦伤害事件：氧气不掉，原版的溺水判定根本没有机会触发，
 * 比逐个取消伤害源更稳，也不用管玩家是在水里、岩浆里还是骑着船。</p>
 */
public final class WaterproofEvents {
    /** 参与「防水」判定的四个盔甲槽。 */
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private WaterproofEvents() {
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (isWaterproof(player) && player.getAir() < player.getMaxAir()) {
                    player.setAir(player.getMaxAir());
                }
            }
        });
    }

    /** 身上任意一件圆石护甲。 */
    public static boolean isWearingStoneArmor(PlayerEntity player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.getItem() instanceof StoneArmorItem) {
                return true;
            }
        }
        return false;
    }

    /** 正坐在石头船里。 */
    public static boolean isRidingStoneBoat(PlayerEntity player) {
        return player.getVehicle() instanceof DriedStoneBoatEntity;
    }

    /** 防水判定：石头护甲 或 石头船。 */
    public static boolean isWaterproof(PlayerEntity player) {
        return isWearingStoneArmor(player) || isRidingStoneBoat(player);
    }
}
