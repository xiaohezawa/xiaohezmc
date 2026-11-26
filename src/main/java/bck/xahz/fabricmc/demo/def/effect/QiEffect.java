package bck.xahz.fabricmc.demo.def.effect;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import bck.xahz.fabricmc.demo.def.entity.QiEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Poison-like damage-over-time effect. While active it deals 2 damage
 * (1 heart) every {@code qi_effect_interval_ticks} (default 40 ticks = 2 s)
 * with the custom damage type {@code xiaohez:qi_effect}, whose death message
 * is "X was crushed by Qi!" (被启砸死了).
 *
 * <p>The damage timer is keyed to world time, so continuously refreshing the
 * effect duration (which the qi entity does every tick) does NOT postpone the
 * damage.</p>
 */
public class QiEffect extends StatusEffect {
    public static final float DAMAGE_PER_TICK = 2.0F; // 2 滴 = 1 颗心

    public static final RegistryKey<net.minecraft.entity.damage.DamageType> DAMAGE_TYPE_KEY =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, XiaohezMod.id("qi_effect"));

    /**
     * Maps affected player UUID to the qi entity that poisoned them, so the
     * damage can be attributed to the correct block (death message + killer).
     */
    public static final Map<UUID, QiEntity> ACTIVE_SOURCES = new HashMap<>();

    /**
     * World time (ticks) of the last damage dealt by this effect per player.
     */
    public static final Map<UUID, Long> LAST_DAMAGE_TICKS = new HashMap<>();

    public QiEffect(StatusEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        // Tick every tick; the actual damage interval is managed below with
        // world time so refreshing the effect duration cannot delay damage.
        return true;
    }

    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity.getWorld().isClient()) {
            return;
        }

        long now = entity.getWorld().getTime();
        int interval = XiaohezConfig.getQiEffectIntervalTicks();
        Long lastDamage = LAST_DAMAGE_TICKS.get(entity.getUuid());

        if (lastDamage == null) {
            // First tick while active: start the timer, damage comes later.
            LAST_DAMAGE_TICKS.put(entity.getUuid(), now);
            return;
        }

        if (now - lastDamage < interval) {
            return;
        }

        LAST_DAMAGE_TICKS.put(entity.getUuid(), now);

        QiEntity source = ACTIVE_SOURCES.get(entity.getUuid());
        if (source != null && !source.isRemoved()) {
            entity.damage(
                    entity.getWorld().getDamageSources().create(DAMAGE_TYPE_KEY, source),
                    DAMAGE_PER_TICK
            );
        } else {
            entity.damage(
                    entity.getWorld().getDamageSources().create(DAMAGE_TYPE_KEY),
                    DAMAGE_PER_TICK
            );
        }
    }
}
