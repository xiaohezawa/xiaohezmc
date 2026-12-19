package bck.xahz.fabricmc.demo.def.potion;

import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.potion.Potion;

/**
 * 重生药水（{@code xiaohez:respawn_potion}）：喝下或待在药水云里获得 30 秒「无畏」。
 *
 * <p>由「任意形态的瞬间死亡药水 + 发酵蜘蛛眼」酿出；普通 / 喷溅 / 滞留三种形态共用同一个
 * 药水种类（形态由瓶子本身决定，见原版 {@code BrewingStandBlockEntity}），所以只注册一条配方。</p>
 */
public class RespawnPotion extends Potion {
    /** 「无畏」持续 30 秒。 */
    public static final int DAUNTLESS_TICKS = 20 * 30;

    public RespawnPotion() {
        super("respawn_potion", new StatusEffectInstance(ModEffects.DAUNTLESS, DAUNTLESS_TICKS));
    }
}
