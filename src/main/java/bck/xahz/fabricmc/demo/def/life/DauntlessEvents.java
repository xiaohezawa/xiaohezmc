package bck.xahz.fabricmc.demo.def.life;

import bck.xahz.fabricmc.demo.def.effect.DauntlessEffect;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 「无畏」效果的免死拦截。
 *
 * <p>用 Fabric 的 {@code ALLOW_DEATH} 事件——它在实体**真的要死**的那一刻触发，返回 false 就能
 * 取消这次死亡。这样做不会误判：普通伤害、护甲、吸收、抗性都已经算完了，只有「接下来会死」
 * 才拦得住，因此不需要自己去猜「这一下致不致命」。</p>
 *
 * <p>另外每 tick 扫一次待回血的玩家（见 {@link DauntlessEffect#tickHeal}）。</p>
 */
public final class DauntlessEvents {
    private DauntlessEvents() {
    }

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player)) {
                return true;
            }
            if (!player.hasStatusEffect(ModEffects.DAUNTLESS)) {
                return true;
            }
            // 掉进虚空就算了，救回来只会困在虚空里。
            boolean outOfWorld = source.getTypeRegistryEntry().getKey()
                    .map(key -> key.equals(DamageTypes.OUT_OF_WORLD))
                    .orElse(false);
            if (outOfWorld) {
                return true;
            }
            // 返回 false = 取消这次死亡。
            return !DauntlessEffect.rescue(player);
        });

        ServerTickEvents.END_SERVER_TICK.register(DauntlessEffect::tickHeal);
    }
}
