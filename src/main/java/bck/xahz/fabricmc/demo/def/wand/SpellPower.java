package bck.xahz.fabricmc.demo.def.wand;

import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import net.minecraft.server.network.ServerPlayerEntity;

/** 「法术提升」的伤害加成：施法者身上带该效果时，给伤害型法术加上配置里的固定值。 */
public final class SpellPower {
    private SpellPower() {
    }

    public static float boostDamage(ServerPlayerEntity caster, float base) {
        if (caster != null && caster.hasStatusEffect(ModEffects.SPELL_POWER)) {
            return base + XiaohezConfig.magic().spellPowerDamageBonus;
        }
        return base;
    }
}
