package bck.xahz.fabricmc.demo.def.effect;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEffects {
    /**
     * Poison-like damage over time, 2 HP every 1.25 s.
     */
    public static final StatusEffect QI_EFFECT =
            new QiEffect(StatusEffectCategory.HARMFUL, 0x4E9331);

    private ModEffects() {
    }

    public static void init() {
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("qi_effect"), QI_EFFECT);
    }
}
