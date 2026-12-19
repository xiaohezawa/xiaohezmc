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

    /**
     * 瞬间死亡：瞬发效果，生效即以致死伤害击杀，死亡提示是原版那句「被魔法击败了」。
     */
    public static final StatusEffect INSTANT_DEATH = new InstantDeathEffect();

    /**
     * 闷热：持续伤害 + 着火动画，死亡提示「X的风扇被Y关掉了」。
     */
    /** 无畏：重生药水的护身效果，30 秒内受到致命一击不会死。 */
    public static final StatusEffect DAUNTLESS = new DauntlessEffect();

    /** 法术提升：加快魔力回复，并给伤害型法术加伤。 */
    public static final StatusEffect SPELL_POWER = new SpellPowerEffect();

    /** 死而不生：死亡时不再自动获得生命之石，只挡下那一次。 */
    public static final StatusEffect DEATHLESS = new DeathlessEffect();

    /** 闷热。 */
    public static final StatusEffect HEATING =
            new HeatingEffect(StatusEffectCategory.HARMFUL, 0xFF7A00);

    private ModEffects() {
    }

    public static void init() {
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("qi_effect"), QI_EFFECT);
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("instant_death"), INSTANT_DEATH);
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("heating"), HEATING);
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("dauntless"), DAUNTLESS);
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("spell_power"), SPELL_POWER);
        Registry.register(Registries.STATUS_EFFECT, XiaohezMod.id("deathless"), DEATHLESS);
    }
}
