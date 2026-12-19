package bck.xahz.fabricmc.demo.def.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * 法术提升：本身不做每 tick 结算，作用在魔力回复与法术伤害的结算处
 * （见 {@link bck.xahz.fabricmc.demo.def.wand.ManaManager} 与
 * {@link bck.xahz.fabricmc.demo.def.wand.SpellPower}）。
 */
public class SpellPowerEffect extends StatusEffect {
    public SpellPowerEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0x7B68EE);
    }
}
