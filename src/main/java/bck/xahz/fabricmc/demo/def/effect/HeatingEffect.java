package bck.xahz.fabricmc.demo.def.effect;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 「闷热」：继承原版 {@link StatusEffect}，伤害节奏和「启的诅咒」（{@link QiEffect}）一样——
 * 持续期间每 {@code qi_effect_interval_ticks}（默认 40 tick = 2 秒）扣 2 点血，
 * 用的是自己的伤害类型 {@code xiaohez:heating}，死亡提示是「X的风扇被关掉了」；
 * 如果有人（扔风扇断电器的那个）在，就是「X的风扇被Y关掉了」。
 *
 * <p>「着火的动画」是让它真的处于着火状态，但同时塞一份**不带图标、不带粒子**的抗火效果，
 * 把原版那 1 点/秒的火焰伤害吃掉——不然身上那团火偶尔会抢走最后一击，
 * 死亡提示就变成原版的「被烧死了」，而不是我们要的那句。</p>
 *
 * <p>伤害计时器绑在 world time 上，所以反复刷新效果时长不会推迟掉血。</p>
 */
public class HeatingEffect extends StatusEffect {
    /** 每次结算的伤害：2 点 = 1 颗心。 */
    public static final float DAMAGE_PER_TICK = 2.0F;

    /** 火焰动画维持的秒数，每次刷新时补一次。 */
    public static final int FIRE_SECONDS = 4;

    public static final RegistryKey<DamageType> DAMAGE_TYPE_KEY =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, XiaohezMod.id("heating"));

    /** 受害者的 UUID -> 关掉他风扇的那个人（谁扔的断电器）。 */
    public static final Map<UUID, UUID> SOURCES = new HashMap<>();

    /** 每个受害者上一次掉血的 world time。 */
    public static final Map<UUID, Long> LAST_DAMAGE_TICKS = new HashMap<>();

    public HeatingEffect(StatusEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity.getWorld().isClient()) {
            return;
        }

        // 着火动画。抗火效果只是把火焰伤害吃掉，保证死因是我们的伤害类型；
        // 不覆盖玩家身上更强的抗火（addStatusEffect 默认不强行覆盖）。
        entity.addStatusEffect(new StatusEffectInstance(
                StatusEffects.FIRE_RESISTANCE, 60, 0, false, false, false));
        entity.setOnFireFor(FIRE_SECONDS);

        long now = entity.getWorld().getTime();
        int interval = XiaohezConfig.qi().effectIntervalTicks;
        Long lastDamage = LAST_DAMAGE_TICKS.get(entity.getUuid());
        if (lastDamage == null) {
            LAST_DAMAGE_TICKS.put(entity.getUuid(), now);
            return;
        }
        if (now - lastDamage < interval) {
            return;
        }
        LAST_DAMAGE_TICKS.put(entity.getUuid(), now);

        DamageSource source = null;
        UUID sourceId = SOURCES.get(entity.getUuid());
        if (sourceId != null && entity.getServer() != null) {
            ServerPlayerEntity sourcePlayer = entity.getServer().getPlayerManager().getPlayer(sourceId);
            if (sourcePlayer != null) {
                source = entity.getWorld().getDamageSources().create(DAMAGE_TYPE_KEY, sourcePlayer);
            }
        }
        if (source == null) {
            source = entity.getWorld().getDamageSources().create(DAMAGE_TYPE_KEY);
        }
        entity.damage(source, DAMAGE_PER_TICK);
    }

    @Override
    public void onRemoved(LivingEntity entity, net.minecraft.entity.attribute.AttributeContainer attributes, int amplifier) {
        super.onRemoved(entity, attributes, amplifier);
        LAST_DAMAGE_TICKS.remove(entity.getUuid());
        entity.extinguish();
    }
}
