package bck.xahz.fabricmc.demo.def.potion;

import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.potion.Potion;

/**
 * 「瞬间死亡药水」的药水类型，继承原版 {@link Potion}。
 *
 * <p>用带名字的构造器，翻译键才会是 {@code item.minecraft.potion.effect.instant_death}
 * （如果不给名字，原版会退而用注册 id 的 path，两者这里其实一样）。效果给 1 tick，
 * 瞬发效果只用得着这一 tick。</p>
 */
public class InstantDeathPotion extends Potion {
    public InstantDeathPotion() {
        super("instant_death", new StatusEffectInstance(ModEffects.INSTANT_DEATH, 1));
    }
}
