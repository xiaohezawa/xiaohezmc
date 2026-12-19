package bck.xahz.fabricmc.demo.def.advancement;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.advancement.Advancement;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 用代码发进度的小工具。
 *
 * <p>原版进度的触发条件基本都是「数据包能描述的事件」，像「被启拴住」这种模组自己实现的机制
 * 没法用原版触发器表达，所以对应的进度在 JSON 里写 {@code "trigger": "minecraft:impossible"}，
 * 由模组代码在真正发生的那一刻调用这里发出去。</p>
 */
public final class ModAdvancements {
    private ModAdvancements() {
    }

    /**
     * 给玩家发一个模组进度。
     *
     * @param player    目标玩家
     * @param path      进度 id 的路径（例如 {@code leashed_by_qi}）
     * @param criterion JSON 里写的判定名（本模组统一用 {@code code}）
     */
    public static void grant(ServerPlayerEntity player, String path, String criterion) {
        if (player == null || player.getServer() == null) {
            return;
        }
        Advancement advancement = player.getServer().getAdvancementLoader().get(XiaohezMod.id(path));
        if (advancement == null) {
            return;
        }
        player.getAdvancementTracker().grantCriterion(advancement, criterion);
    }
}
