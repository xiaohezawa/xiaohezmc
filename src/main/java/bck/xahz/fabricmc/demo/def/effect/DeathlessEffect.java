package bck.xahz.fabricmc.demo.def.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * 死而不生：带在身上时，那一次死亡不再自动发放生命之石；死亡结算时消耗掉该效果，
 * 只挡一次。具体见 {@link bck.xahz.fabricmc.demo.def.life.LifeGemEvents}。
 */
public class DeathlessEffect extends StatusEffect {
    public DeathlessEffect() {
        super(StatusEffectCategory.NEUTRAL, 0x6A3FA0);
    }
}
